package com.enterprisehub.dashboard.mapper;

import com.enterprisehub.dashboard.vo.DashboardApplicationVo;
import com.enterprisehub.dashboard.vo.DashboardDepartmentVo;
import com.enterprisehub.dashboard.vo.DashboardTrendVo;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DashboardMapper {

    @Select("""
            <script>
            select count(*) as totalCount,
                   sum(case when status in ('PENDING_APPROVAL', 'PROCESSING') then 1 else 0 end) as pendingCount,
                   sum(case when status = 'APPROVED' then 1 else 0 end) as approvedCount,
                   sum(case when status = 'COMPLETED' then 1 else 0 end) as completedCount,
                   coalesce(sum(amount), 0) as totalAmount
            from business_application
            where deleted = 0
              and created_at &gt;= #{startedAt}
              and created_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and applicant_id = #{userId}
                </when>
                <otherwise>
                  and department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            </script>
            """)
    ApplicationAggregate selectApplicationAggregate(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select coalesce(sum(e.total_amount), 0)
            from expense e
            join business_application a on a.id = e.application_id and a.deleted = 0
            where e.deleted = 0
              and e.finance_status = 'REIMBURSED'
              and e.reimbursement_at &gt;= #{startedAt}
              and e.reimbursement_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and a.applicant_id = #{userId}
                </when>
                <otherwise>
                  and a.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            </script>
            """)
    BigDecimal selectReimbursedAmount(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select count(*)
            from asset
            where deleted = 0
              and status = 'IN_USE'
              and updated_at &gt;= #{startedAt}
              and updated_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and custodian_id = #{userId}
                </when>
                <otherwise>
                  and department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            </script>
            """)
    Long selectInUseAssetCount(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select count(*)
            from contract
            where deleted = 0
              and status = 'ACTIVE'
              and updated_at &gt;= #{startedAt}
              and updated_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and owner_id = #{userId}
                </when>
                <otherwise>
                  and department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            </script>
            """)
    Long selectActiveContractCount(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select date_format(created_at, '%Y-%m') as month,
                   count(*) as applicationCount,
                   sum(case when status = 'APPROVED' then 1 else 0 end) as approvedCount,
                   sum(case when status = 'COMPLETED' then 1 else 0 end) as completedCount,
                   coalesce(sum(amount), 0) as totalAmount
            from business_application
            where deleted = 0
              and created_at &gt;= #{startedAt}
              and created_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and applicant_id = #{userId}
                </when>
                <otherwise>
                  and department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by date_format(created_at, '%Y-%m')
            order by month asc
            </script>
            """)
    List<DashboardTrendVo> selectTrend(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select a.department_id as departmentId,
                   d.dept_name as departmentName,
                   count(*) as applicationCount,
                   coalesce(sum(a.amount), 0) as totalAmount,
                   sum(case when a.status = 'COMPLETED' then 1 else 0 end) as completedCount
            from business_application a
            left join sys_department d on d.id = a.department_id
            where a.deleted = 0
              and a.created_at &gt;= #{startedAt}
              and a.created_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and a.applicant_id = #{userId}
                </when>
                <otherwise>
                  and a.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by a.department_id, d.dept_name
            order by applicationCount desc, a.department_id asc
            </script>
            """)
    List<DashboardDepartmentVo> selectDepartments(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select type,
                   count(*) as totalCount,
                   sum(case when status in ('PENDING_APPROVAL', 'PROCESSING') then 1 else 0 end) as pendingCount,
                   sum(case when status = 'APPROVED' then 1 else 0 end) as approvedCount,
                   sum(case when status = 'COMPLETED' then 1 else 0 end) as completedCount,
                   coalesce(sum(amount), 0) as totalAmount
            from business_application
            where deleted = 0
              and created_at &gt;= #{startedAt}
              and created_at &lt; #{endedAt}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and applicant_id = #{userId}
                </when>
                <otherwise>
                  and department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by type
            order by totalCount desc, type asc
            </script>
            """)
    List<DashboardApplicationVo> selectApplications(
            @Param("startedAt") LocalDateTime startedAt,
            @Param("endedAt") LocalDateTime endedAt,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    record ApplicationAggregate(
            Long totalCount,
            Long pendingCount,
            Long approvedCount,
            Long completedCount,
            BigDecimal totalAmount
    ) {
    }
}
