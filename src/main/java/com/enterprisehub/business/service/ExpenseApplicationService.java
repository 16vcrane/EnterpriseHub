package com.enterprisehub.business.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.enterprisehub.application.domain.ApplicationStateMachine;
import com.enterprisehub.application.domain.ApplicationStatus;
import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.application.service.BusinessNumberGenerator;
import com.enterprisehub.business.domain.ExpenseAmountRules;
import com.enterprisehub.business.domain.ExpenseFinanceStatus;
import com.enterprisehub.business.dto.ExpenseCreateRequest;
import com.enterprisehub.business.dto.ExpenseItemRequest;
import com.enterprisehub.business.dto.ExpenseUpdateRequest;
import com.enterprisehub.business.entity.ExpenseEntity;
import com.enterprisehub.business.entity.ExpenseItemEntity;
import com.enterprisehub.business.mapper.ExpenseItemMapper;
import com.enterprisehub.business.mapper.ExpenseMapper;
import com.enterprisehub.business.vo.ExpenseDetailVo;
import com.enterprisehub.business.vo.ExpenseItemVo;
import com.enterprisehub.business.vo.ExpenseVo;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.service.OutboxEventService;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class ExpenseApplicationService {

    private final ExpenseMapper expenseMapper;
    private final ExpenseItemMapper expenseItemMapper;
    private final BusinessApplicationMapper applicationMapper;
    private final BusinessApplicationApprovalChecker approvalChecker;
    private final DepartmentMapper departmentMapper;
    private final BusinessNumberGenerator numberGenerator;
    private final OutboxEventService outboxEventService;

    public ExpenseApplicationService(
            ExpenseMapper expenseMapper,
            ExpenseItemMapper expenseItemMapper,
            BusinessApplicationMapper applicationMapper,
            BusinessApplicationApprovalChecker approvalChecker,
            DepartmentMapper departmentMapper,
            BusinessNumberGenerator numberGenerator,
            OutboxEventService outboxEventService
    ) {
        this.expenseMapper = expenseMapper;
        this.expenseItemMapper = expenseItemMapper;
        this.applicationMapper = applicationMapper;
        this.approvalChecker = approvalChecker;
        this.departmentMapper = departmentMapper;
        this.numberGenerator = numberGenerator;
        this.outboxEventService = outboxEventService;
    }

    public PageResponse<ExpenseVo> page(int page, int size, ExpenseFinanceStatus financeStatus, CurrentUser currentUser) {
        List<ExpenseEntity> all = expenseMapper.selectList(new LambdaQueryWrapper<ExpenseEntity>()
                .eq(financeStatus != null, ExpenseEntity::getFinanceStatus, financeStatus)
                .orderByDesc(ExpenseEntity::getCreatedAt)
                .orderByDesc(ExpenseEntity::getId));
        Map<Long, BusinessApplicationEntity> applications = all.isEmpty()
                ? Map.of()
                : applicationMapper.selectBatchIds(all.stream().map(ExpenseEntity::getApplicationId).toList())
                        .stream()
                        .collect(Collectors.toMap(BusinessApplicationEntity::getId, Function.identity()));
        List<ExpenseEntity> accessible = all.stream()
                .filter(expense -> canAccess(applications.get(expense.getApplicationId()), currentUser))
                .toList();
        int fromIndex = Math.min((page - 1) * size, accessible.size());
        int toIndex = Math.min(fromIndex + size, accessible.size());
        return PageResponse.of(
                accessible.subList(fromIndex, toIndex).stream().map(this::toVo).toList(),
                accessible.size(),
                page,
                size
        );
    }

    public ExpenseDetailVo get(Long id, CurrentUser currentUser) {
        ExpenseEntity expense = requiredAccessible(id, currentUser);
        return new ExpenseDetailVo(
                toVo(expense),
                expenseItemMapper.selectByExpenseId(id).stream().map(this::toItemVo).toList()
        );
    }

    @Transactional
    public ExpenseVo create(ExpenseCreateRequest request, CurrentUser currentUser) {
        BusinessApplicationEntity application = approvalChecker.required(request.applicationId());
        requireApplicantAndEditable(application, currentUser);
        validateAmounts(request.totalAmount(), request.items());
        LocalDateTime now = LocalDateTime.now();
        ExpenseEntity expense = new ExpenseEntity();
        expense.setApplicationId(request.applicationId());
        expense.setExpenseNo(numberGenerator.nextExpenseNo());
        expense.setExpenseType(request.expenseType());
        expense.setTotalAmount(request.totalAmount());
        expense.setCurrency(request.currency() == null || request.currency().isBlank() ? "CNY" : request.currency());
        expense.setInvoiceCount(invoiceCount(request.items()));
        expense.setFinanceStatus(ExpenseFinanceStatus.PENDING);
        expense.setCreatedAt(now);
        expense.setUpdatedAt(now);
        expense.setDeleted(0);
        expense.setVersion(0);
        expenseMapper.insert(expense);
        replaceItems(expense.getId(), request.items(), now);
        return toVo(expense);
    }

    @Transactional
    public ExpenseVo update(Long id, ExpenseUpdateRequest request, CurrentUser currentUser) {
        ExpenseEntity expense = requiredAccessible(id, currentUser);
        BusinessApplicationEntity application = approvalChecker.required(expense.getApplicationId());
        requireApplicantAndEditable(application, currentUser);
        if (expense.getFinanceStatus() != ExpenseFinanceStatus.PENDING) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "reimbursed expense cannot be edited");
        }
        validateAmounts(request.totalAmount(), request.items());
        expense.setExpenseType(request.expenseType());
        expense.setTotalAmount(request.totalAmount());
        expense.setCurrency(request.currency() == null || request.currency().isBlank() ? "CNY" : request.currency());
        expense.setInvoiceCount(invoiceCount(request.items()));
        expense.setUpdatedAt(LocalDateTime.now());
        updateExpense(expense);
        replaceItems(expense.getId(), request.items(), expense.getUpdatedAt());
        return toVo(expense);
    }

    @Transactional
    public ExpenseVo financeProcess(Long id, CurrentUser currentUser) {
        ExpenseEntity expense = requiredAccessible(id, currentUser);
        if (expense.getFinanceStatus() != ExpenseFinanceStatus.PENDING) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "expense has already been reimbursed");
        }
        BusinessApplicationEntity application = approvalChecker.requireApproved(expense.getApplicationId());
        if (!canAccess(application, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "expense not found");
        }
        LocalDateTime now = LocalDateTime.now();
        expense.setFinanceStatus(ExpenseFinanceStatus.REIMBURSED);
        expense.setReimbursementAt(now);
        expense.setUpdatedAt(now);
        updateExpense(expense);

        application.setStatus(ApplicationStateMachine.complete(application.getStatus()));
        application.setCompletedAt(now);
        application.setUpdatedAt(now);
        if (applicationMapper.updateById(application) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "application was modified by another request");
        }
        outboxEventService.record(
                OutboxEventType.EXPENSE_REIMBURSED,
                expense.getId(),
                Map.of(
                        "expenseId", expense.getId(),
                        "expenseNo", expense.getExpenseNo(),
                        "amount", expense.getTotalAmount(),
                        "userId", currentUser.id()
                )
        );
        outboxEventService.record(
                OutboxEventType.APPLICATION_COMPLETED,
                application.getId(),
                Map.of(
                        "applicationId", application.getId(),
                        "type", application.getType()
                )
        );
        return toVo(expense);
    }

    private ExpenseEntity requiredAccessible(Long id, CurrentUser currentUser) {
        ExpenseEntity expense = expenseMapper.selectById(id);
        if (expense == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "expense not found");
        }
        BusinessApplicationEntity application = approvalChecker.required(expense.getApplicationId());
        if (!canAccess(application, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "expense not found");
        }
        return expense;
    }

    private void requireApplicantAndEditable(BusinessApplicationEntity application, CurrentUser currentUser) {
        if (!currentUser.id().equals(application.getApplicantId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "only the applicant can modify this expense");
        }
        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "expense application is not editable");
        }
    }

    private boolean canAccess(BusinessApplicationEntity application, CurrentUser currentUser) {
        if (application == null) {
            return false;
        }
        if (currentUser.dataScope() == DataScope.ALL) {
            return true;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            return currentUser.id().equals(application.getApplicantId());
        }
        return departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(application.getDepartmentId());
    }

    private void validateAmounts(BigDecimal totalAmount, List<ExpenseItemRequest> items) {
        ExpenseAmountRules.requireTotalMatches(
                totalAmount,
                items.stream().map(ExpenseItemRequest::amount).toList()
        );
    }

    private int invoiceCount(List<ExpenseItemRequest> items) {
        return (int) items.stream().filter(item -> item.invoiceFileId() != null).count();
    }

    private void replaceItems(Long expenseId, List<ExpenseItemRequest> requests, LocalDateTime now) {
        expenseItemMapper.delete(new LambdaQueryWrapper<ExpenseItemEntity>()
                .eq(ExpenseItemEntity::getExpenseId, expenseId));
        for (ExpenseItemRequest request : requests) {
            ExpenseItemEntity item = new ExpenseItemEntity();
            item.setExpenseId(expenseId);
            item.setExpenseDate(request.expenseDate());
            item.setCategoryCode(request.categoryCode());
            item.setDescription(request.description());
            item.setAmount(request.amount());
            item.setInvoiceFileId(request.invoiceFileId());
            item.setCreatedAt(now);
            expenseItemMapper.insert(item);
        }
    }

    private void updateExpense(ExpenseEntity expense) {
        if (expenseMapper.updateById(expense) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "expense was modified by another request");
        }
    }

    private ExpenseVo toVo(ExpenseEntity expense) {
        return new ExpenseVo(
                expense.getId(),
                expense.getApplicationId(),
                expense.getExpenseNo(),
                expense.getExpenseType(),
                expense.getTotalAmount(),
                expense.getCurrency(),
                expense.getInvoiceCount(),
                expense.getFinanceStatus(),
                expense.getReimbursementAt(),
                expense.getCreatedAt(),
                expense.getUpdatedAt(),
                expense.getVersion()
        );
    }

    private ExpenseItemVo toItemVo(ExpenseItemEntity item) {
        return new ExpenseItemVo(
                item.getId(),
                item.getExpenseDate(),
                item.getCategoryCode(),
                item.getDescription(),
                item.getAmount(),
                item.getInvoiceFileId()
        );
    }
}
