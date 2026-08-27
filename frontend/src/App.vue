<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from "vue";
import {
  Bot,
  Bell,
  BarChart3,
  CheckSquare,
  ChevronRight,
  ClipboardList,
  Download,
  FileDown,
  LayoutDashboard,
  LogOut,
  RefreshCw,
  Search,
  Send,
  ShieldCheck,
  X
} from "lucide-vue-next";
import { clearToken, login, request, savedToken } from "./api";

const activeView = ref("dashboard");
const currentUser = ref(null);
const loading = ref(false);
const errorMessage = ref("");
const loginForm = reactive({ username: "admin", password: "Admin@123456" });
const loginBusy = ref(false);
const applications = ref([]);
const applicationTotal = ref(0);
const applicationFilters = reactive({ type: "", status: "" });
const approvalTasks = ref([]);
const approvalHistory = ref([]);
const notifications = ref([]);
const notificationTotal = ref(0);
const overview = ref(null);
const trend = ref([]);
const departmentStats = ref([]);
const applicationStats = ref([]);
const exportsList = ref([]);
const exportTotal = ref(0);
const approveDialog = reactive({ open: false, task: null, comment: "", action: "approve" });
const aiKnowledge = reactive({ question: "", answer: null, busy: false });
const aiAnalytics = reactive({ question: "", result: null, busy: false });
let exportPollTimer;

const navigation = [
  { id: "dashboard", label: "运营总览", icon: LayoutDashboard },
  { id: "applications", label: "业务申请", icon: ClipboardList },
  { id: "approvals", label: "待办审批", icon: CheckSquare },
  { id: "ai", label: "AI 助手", icon: Bot },
  { id: "notifications", label: "我的通知", icon: Bell },
  { id: "exports", label: "导出中心", icon: FileDown }
];

const title = computed(() => navigation.find((item) => item.id === activeView.value)?.label || "EnterpriseHub");
const unreadCount = computed(() => notifications.value.filter((item) => item.status === "UNREAD").length);
const canAuditExport = computed(() => currentUser.value?.permissions?.includes("audit:read"));

onMounted(async () => {
  if (savedToken()) {
    await initialize();
  }
});

onBeforeUnmount(() => window.clearInterval(exportPollTimer));

watch(activeView, () => refreshView());

async function initialize() {
  try {
    currentUser.value = await request("/auth/me");
    await refreshView();
  } catch (error) {
    clearToken();
    currentUser.value = null;
    errorMessage.value = error.message;
  }
}

async function submitLogin() {
  loginBusy.value = true;
  errorMessage.value = "";
  try {
    await login(loginForm.username, loginForm.password);
    await initialize();
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    loginBusy.value = false;
  }
}

async function refreshView() {
  if (!currentUser.value) return;
  loading.value = true;
  errorMessage.value = "";
  try {
    if (activeView.value === "dashboard") await loadDashboard();
    if (activeView.value === "applications") await loadApplications();
    if (activeView.value === "approvals") await loadApprovals();
    if (activeView.value === "notifications") await loadNotifications();
    if (activeView.value === "exports") await loadExports();
  } catch (error) {
    errorMessage.value = error.message;
    if (error.status === 401) signOut();
  } finally {
    loading.value = false;
  }
}

async function loadDashboard() {
  const [overviewResult, trendResult, departmentResult, applicationResult] = await Promise.all([
    request("/dashboard/overview"),
    request("/dashboard/trend"),
    request("/dashboard/departments"),
    request("/dashboard/applications")
  ]);
  overview.value = overviewResult;
  trend.value = trendResult;
  departmentStats.value = departmentResult;
  applicationStats.value = applicationResult;
}

async function loadApplications() {
  const params = new URLSearchParams({ page: "1", size: "20" });
  if (applicationFilters.type) params.set("type", applicationFilters.type);
  if (applicationFilters.status) params.set("status", applicationFilters.status);
  const result = await request(`/applications?${params}`);
  applications.value = result.records;
  applicationTotal.value = result.total;
}

async function loadApprovals() {
  const [todo, history] = await Promise.all([
    request("/approvals/todo?page=1&size=20"),
    request("/approvals/history?page=1&size=10")
  ]);
  approvalTasks.value = todo.records;
  approvalHistory.value = history.records;
}

async function loadNotifications() {
  const result = await request("/notifications?page=1&size=50");
  notifications.value = result.records;
  notificationTotal.value = result.total;
}

async function loadExports() {
  const result = await request("/exports?page=1&size=20");
  exportsList.value = result.records;
  exportTotal.value = result.total;
  window.clearInterval(exportPollTimer);
  if (exportsList.value.some((item) => item.status === "NEW" || item.status === "RUNNING")) {
    exportPollTimer = window.setInterval(loadExports, 3000);
  }
}

async function markRead(notification) {
  if (notification.status === "READ") return;
  await request(`/notifications/${notification.id}/read`, { method: "PATCH" });
  notification.status = "READ";
}

async function markAllRead() {
  await request("/notifications/read-all", { method: "PATCH" });
  notifications.value.forEach((item) => { item.status = "READ"; });
}

function openApproval(task, action) {
  approveDialog.open = true;
  approveDialog.task = task;
  approveDialog.action = action;
  approveDialog.comment = "";
}

async function submitApproval() {
  const task = approveDialog.task;
  const endpoint = approveDialog.action === "approve"
    ? `/approvals/${task.id}/approve`
    : `/approvals/${task.id}/reject`;
  const body = approveDialog.action === "approve"
    ? { comment: approveDialog.comment || null }
    : { comment: approveDialog.comment };
  try {
    await request(endpoint, { method: "POST", body: JSON.stringify(body) });
    approveDialog.open = false;
    await loadApprovals();
  } catch (error) {
    errorMessage.value = error.message;
  }
}

async function createExport(exportType) {
  try {
    await request("/exports", { method: "POST", body: JSON.stringify({ exportType }) });
    await loadExports();
  } catch (error) {
    errorMessage.value = error.message;
  }
}

async function askKnowledge() {
  if (!aiKnowledge.question.trim()) return;
  aiKnowledge.busy = true;
  errorMessage.value = "";
  try {
    aiKnowledge.answer = await request("/ai/knowledge/ask", {
      method: "POST",
      body: JSON.stringify({ question: aiKnowledge.question.trim() })
    });
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    aiKnowledge.busy = false;
  }
}

async function queryAnalytics() {
  if (!aiAnalytics.question.trim()) return;
  aiAnalytics.busy = true;
  errorMessage.value = "";
  try {
    aiAnalytics.result = await request("/ai/analytics/query", {
      method: "POST",
      body: JSON.stringify({ question: aiAnalytics.question.trim() })
    });
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    aiAnalytics.busy = false;
  }
}

function useKnowledgePrompt(question) {
  aiKnowledge.question = question;
}

function useAnalyticsPrompt(question) {
  aiAnalytics.question = question;
}

async function downloadExport(task) {
  try {
    const result = await request(`/exports/${task.id}/download-url`);
    window.open(result.downloadUrl, "_blank", "noopener,noreferrer");
  } catch (error) {
    errorMessage.value = error.message;
  }
}

async function signOut() {
  try {
    if (savedToken()) await request("/auth/logout", { method: "POST" });
  } catch {
    // Local token removal is still required if the server session already expired.
  } finally {
    clearToken();
    currentUser.value = null;
    activeView.value = "dashboard";
    window.clearInterval(exportPollTimer);
  }
}

function formatAmount(value) {
  return new Intl.NumberFormat("zh-CN", { style: "currency", currency: "CNY" }).format(value || 0);
}

function formatDate(value) {
  return value ? new Intl.DateTimeFormat("zh-CN", { dateStyle: "medium", timeStyle: "short" }).format(new Date(`${value}Z`)) : "-";
}

function formatPlainAmount(value) {
  return value === null || value === undefined ? "-" : formatAmount(value);
}
</script>

<template>
  <main v-if="!currentUser" class="login-shell">
    <section class="login-panel" aria-labelledby="login-title">
      <div class="brand-mark">EH</div>
      <p class="eyebrow">Enterprise collaboration</p>
      <h1 id="login-title">EnterpriseHub</h1>
      <p class="login-copy">业务协同与运营管理</p>
      <form class="login-form" @submit.prevent="submitLogin">
        <label>
          <span>账号</span>
          <input v-model="loginForm.username" autocomplete="username" required />
        </label>
        <label>
          <span>密码</span>
          <input v-model="loginForm.password" type="password" autocomplete="current-password" required />
        </label>
        <p v-if="errorMessage" class="form-error">{{ errorMessage }}</p>
        <button class="primary-button" :disabled="loginBusy" type="submit">
          <ShieldCheck :size="17" />
          {{ loginBusy ? "正在验证" : "登录系统" }}
        </button>
      </form>
    </section>
  </main>

  <main v-else class="app-shell">
    <aside class="sidebar">
      <div class="sidebar-brand">
        <div class="brand-mark small">EH</div>
        <div>
          <strong>EnterpriseHub</strong>
          <span>运营管理</span>
        </div>
      </div>
      <nav aria-label="主导航">
        <button
          v-for="item in navigation"
          :key="item.id"
          class="nav-item"
          :class="{ active: activeView === item.id }"
          type="button"
          @click="activeView = item.id"
        >
          <component :is="item.icon" :size="18" />
          <span>{{ item.label }}</span>
          <b v-if="item.id === 'notifications' && unreadCount">{{ unreadCount }}</b>
        </button>
      </nav>
      <button class="nav-item sign-out" type="button" @click="signOut">
        <LogOut :size="18" />
        <span>退出登录</span>
      </button>
    </aside>

    <section class="workspace">
      <header class="topbar">
        <div>
          <p class="eyebrow">工作台</p>
          <h1>{{ title }}</h1>
        </div>
        <div class="user-chip">
          <span class="avatar">{{ currentUser.realName?.slice(0, 1) || currentUser.username.slice(0, 1) }}</span>
          <div>
            <strong>{{ currentUser.realName }}</strong>
            <span>{{ currentUser.dataScope }} scope</span>
          </div>
        </div>
      </header>

      <p v-if="errorMessage" class="page-error">{{ errorMessage }}</p>

      <section v-if="activeView === 'dashboard'" class="page-content">
        <div class="section-heading">
          <div>
            <h2>今日运营概览</h2>
            <p>审批、资金、资产与合同状态</p>
          </div>
          <button class="icon-button" type="button" title="刷新数据" @click="refreshView">
            <RefreshCw :size="18" :class="{ spinning: loading }" />
          </button>
        </div>

        <div class="metric-grid">
          <article class="metric metric-blue">
            <span>申请总数</span>
            <strong>{{ overview?.applicationCount ?? "-" }}</strong>
            <small>今日创建的业务申请</small>
          </article>
          <article class="metric metric-teal">
            <span>待审批</span>
            <strong>{{ overview?.pendingApplicationCount ?? "-" }}</strong>
            <small>待进入下一步处理</small>
          </article>
          <article class="metric metric-amber">
            <span>已报销金额</span>
            <strong>{{ overview ? formatAmount(overview.reimbursedAmount) : "-" }}</strong>
            <small>按当前数据范围统计</small>
          </article>
          <article class="metric metric-rose">
            <span>在用资产</span>
            <strong>{{ overview?.inUseAssetCount ?? "-" }}</strong>
            <small>{{ overview?.activeContractCount ?? 0 }} 份有效合同</small>
          </article>
        </div>

        <div class="dashboard-grid">
          <section class="data-panel trend-panel">
            <div class="panel-title"><h2>申请趋势</h2><span>近 12 个月</span></div>
            <div v-if="trend.length" class="trend-list">
              <div v-for="item in trend" :key="item.month" class="trend-row">
                <span>{{ item.month }}</span>
                <div class="bar-track"><i :style="{ width: `${Math.min(100, (item.applicationCount / Math.max(...trend.map(v => v.applicationCount || 0), 1)) * 100)}%` }"></i></div>
                <strong>{{ item.applicationCount }}</strong>
              </div>
            </div>
            <p v-else class="empty-state">暂无趋势数据</p>
          </section>
          <section class="data-panel">
            <div class="panel-title"><h2>部门申请</h2><span>当前范围</span></div>
            <table>
              <thead><tr><th>部门</th><th>申请数</th><th>完成</th><th>金额</th></tr></thead>
              <tbody>
                <tr v-for="item in departmentStats" :key="item.departmentId">
                  <td>{{ item.departmentName || "-" }}</td><td>{{ item.applicationCount }}</td><td>{{ item.completedCount }}</td><td>{{ formatAmount(item.totalAmount) }}</td>
                </tr>
              </tbody>
            </table>
          </section>
        </div>
      </section>

      <section v-else-if="activeView === 'applications'" class="page-content">
        <div class="section-heading">
          <div><h2>业务申请</h2><p>按权限和数据范围展示申请记录</p></div>
          <button class="secondary-button" type="button" @click="loadApplications"><Search :size="17" /> 查询</button>
        </div>
        <div class="filter-row">
          <label>类型<input v-model.trim="applicationFilters.type" placeholder="例如 EXPENSE" @keyup.enter="loadApplications" /></label>
          <label>状态<select v-model="applicationFilters.status"><option value="">全部状态</option><option value="DRAFT">DRAFT</option><option value="PROCESSING">PROCESSING</option><option value="APPROVED">APPROVED</option><option value="COMPLETED">COMPLETED</option><option value="REJECTED">REJECTED</option></select></label>
        </div>
        <section class="data-panel table-panel">
          <div class="panel-title"><h2>申请列表</h2><span>{{ applicationTotal }} 条</span></div>
          <table>
            <thead><tr><th>申请编号</th><th>标题</th><th>类型</th><th>金额</th><th>状态</th><th>创建时间</th></tr></thead>
            <tbody>
              <tr v-for="item in applications" :key="item.id">
                <td class="mono">{{ item.applicationNo }}</td><td>{{ item.title }}</td><td>{{ item.type }}</td><td>{{ item.amount ? formatAmount(item.amount) : "-" }}</td><td><span class="status-badge" :data-status="item.status">{{ item.status }}</span></td><td>{{ formatDate(item.createdAt) }}</td>
              </tr>
              <tr v-if="!applications.length"><td colspan="6" class="empty-state">暂无符合条件的申请</td></tr>
            </tbody>
          </table>
        </section>
      </section>

      <section v-else-if="activeView === 'approvals'" class="page-content">
        <div class="section-heading"><div><h2>待办审批</h2><p>仅显示当前用户可处理的审批任务</p></div><button class="icon-button" type="button" title="刷新待办" @click="loadApprovals"><RefreshCw :size="18" /></button></div>
        <section class="data-panel table-panel">
          <div class="panel-title"><h2>当前待办</h2><span>{{ approvalTasks.length }} 项</span></div>
          <table>
            <thead><tr><th>任务编号</th><th>申请</th><th>节点</th><th>状态</th><th>创建时间</th><th>处理</th></tr></thead>
            <tbody>
              <tr v-for="task in approvalTasks" :key="task.id">
                <td class="mono">{{ task.taskNo }}</td><td>{{ task.applicationTitle || task.applicationNo }}</td><td>{{ task.nodeName || task.nodeId }}</td><td><span class="status-badge" :data-status="task.status">{{ task.status }}</span></td><td>{{ formatDate(task.createdAt) }}</td>
                <td><div class="table-actions"><button type="button" class="text-button approve" @click="openApproval(task, 'approve')">同意</button><button type="button" class="text-button reject" @click="openApproval(task, 'reject')">驳回</button></div></td>
              </tr>
              <tr v-if="!approvalTasks.length"><td colspan="6" class="empty-state">没有待处理审批</td></tr>
            </tbody>
          </table>
        </section>
        <section class="data-panel compact-panel">
          <div class="panel-title"><h2>最近审批记录</h2></div>
          <div v-for="record in approvalHistory" :key="record.id" class="history-row"><span class="status-badge" :data-status="record.action">{{ record.action }}</span><strong>{{ record.applicationNo || `任务 #${record.taskId}` }}</strong><span>{{ formatDate(record.createdAt) }}</span></div>
        </section>
      </section>

      <section v-else-if="activeView === 'ai'" class="page-content">
        <div class="section-heading">
          <div>
            <h2>AI 助手</h2>
            <p>知识问答与白名单统计查询</p>
          </div>
          <span v-if="aiKnowledge.busy || aiAnalytics.busy" class="inline-loading">
            <RefreshCw :size="15" class="spinning" />
            处理中
          </span>
        </div>

        <div class="ai-grid">
          <section class="data-panel ai-panel">
            <div class="panel-title">
              <h2>知识问答</h2>
              <span>带来源返回</span>
            </div>
            <form class="ai-form" @submit.prevent="askKnowledge">
              <textarea
                v-model.trim="aiKnowledge.question"
                rows="5"
                placeholder="输入制度、流程或业务规则问题"
                :disabled="aiKnowledge.busy"
              ></textarea>
              <div class="prompt-chips">
                <button type="button" @click="useKnowledgePrompt('费用报销需要满足哪些基础规则？')">费用规则</button>
                <button type="button" @click="useKnowledgePrompt('审批流程的金额路由规则是什么？')">审批路由</button>
                <button type="button" @click="useKnowledgePrompt('资产领用和归还有哪些限制？')">资产制度</button>
              </div>
              <button class="primary-button" type="submit" :disabled="aiKnowledge.busy || !aiKnowledge.question.trim()">
                <Send :size="17" />
                {{ aiKnowledge.busy ? "生成中" : "发送问题" }}
              </button>
            </form>
            <section v-if="aiKnowledge.answer" class="ai-result">
              <h3>回答</h3>
              <p>{{ aiKnowledge.answer.answer }}</p>
              <div v-if="aiKnowledge.answer.riskFlags?.length" class="risk-list">
                <span v-for="flag in aiKnowledge.answer.riskFlags" :key="flag" class="status-badge" data-status="PENDING">{{ flag }}</span>
              </div>
              <div class="source-list">
                <article v-for="source in aiKnowledge.answer.sources" :key="source.reference" class="source-item">
                  <strong>{{ source.title || source.reference }}</strong>
                  <p>{{ source.excerpt }}</p>
                  <small>{{ source.reference }}</small>
                </article>
                <p v-if="!aiKnowledge.answer.sources?.length" class="empty-state">未找到可展示来源</p>
              </div>
              <small class="trace-line">traceId: {{ aiKnowledge.answer.traceId || "-" }}</small>
            </section>
          </section>

          <section class="data-panel ai-panel">
            <div class="panel-title">
              <h2>统计查询</h2>
              <span>SafeQueryCode</span>
            </div>
            <form class="ai-form" @submit.prevent="queryAnalytics">
              <textarea
                v-model.trim="aiAnalytics.question"
                rows="5"
                placeholder="输入申请、费用、合同或资产统计问题"
                :disabled="aiAnalytics.busy"
              ></textarea>
              <div class="prompt-chips">
                <button type="button" @click="useAnalyticsPrompt('按部门统计申请数量')">部门申请数</button>
                <button type="button" @click="useAnalyticsPrompt('按类型统计申请金额')">类型金额</button>
                <button type="button" @click="useAnalyticsPrompt('统计资产状态分布')">资产状态</button>
              </div>
              <button class="primary-button" type="submit" :disabled="aiAnalytics.busy || !aiAnalytics.question.trim()">
                <BarChart3 :size="17" />
                {{ aiAnalytics.busy ? "查询中" : "生成统计" }}
              </button>
            </form>
            <section v-if="aiAnalytics.result" class="ai-result">
              <h3>{{ aiAnalytics.result.safeQueryCode }}</h3>
              <p>{{ aiAnalytics.result.summary }}</p>
              <div v-if="aiAnalytics.result.riskFlags?.length" class="risk-list">
                <span v-for="flag in aiAnalytics.result.riskFlags" :key="flag" class="status-badge" data-status="PENDING">{{ flag }}</span>
              </div>
              <table class="ai-table">
                <thead><tr><th>维度</th><th>数量</th><th>金额</th></tr></thead>
                <tbody>
                  <tr v-for="row in aiAnalytics.result.rows" :key="row.label">
                    <td>{{ row.label }}</td>
                    <td>{{ row.count ?? "-" }}</td>
                    <td>{{ formatPlainAmount(row.amount) }}</td>
                  </tr>
                  <tr v-if="!aiAnalytics.result.rows?.length"><td colspan="3" class="empty-state">暂无统计行</td></tr>
                </tbody>
              </table>
              <div class="source-list">
                <article v-for="source in aiAnalytics.result.sources" :key="source.reference" class="source-item">
                  <strong>{{ source.title || source.reference }}</strong>
                  <p>{{ source.excerpt }}</p>
                  <small>{{ source.reference }}</small>
                </article>
              </div>
              <small class="trace-line">traceId: {{ aiAnalytics.result.traceId || "-" }}</small>
            </section>
          </section>
        </div>
      </section>

      <section v-else-if="activeView === 'notifications'" class="page-content">
        <div class="section-heading"><div><h2>我的通知</h2><p>{{ notificationTotal }} 条通知，{{ unreadCount }} 条未读</p></div><button class="secondary-button" type="button" @click="markAllRead"><CheckSquare :size="17" /> 全部已读</button></div>
        <section class="notification-list">
          <button v-for="item in notifications" :key="item.id" class="notification-row" :class="{ unread: item.status === 'UNREAD' }" type="button" @click="markRead(item)">
            <span class="notification-dot"></span><div><strong>{{ item.title }}</strong><p>{{ item.content }}</p><small>{{ formatDate(item.createdAt) }}</small></div><ChevronRight :size="18" />
          </button>
          <p v-if="!notifications.length" class="empty-state">暂无通知</p>
        </section>
      </section>

      <section v-else-if="activeView === 'exports'" class="page-content">
        <div class="section-heading"><div><h2>导出中心</h2><p>任务在后台生成 CSV，完成后可获取短期下载地址</p></div><button class="icon-button" type="button" title="刷新任务" @click="loadExports"><RefreshCw :size="18" /></button></div>
        <div class="export-actions">
          <button class="primary-button" type="button" @click="createExport('APPLICATIONS')"><FileDown :size="17" /> 导出业务申请</button>
          <button v-if="canAuditExport" class="secondary-button" type="button" @click="createExport('AUDIT_LOGS')"><FileDown :size="17" /> 导出审计日志</button>
        </div>
        <section class="data-panel table-panel">
          <div class="panel-title"><h2>我的导出任务</h2><span>{{ exportTotal }} 项</span></div>
          <table>
            <thead><tr><th>任务编号</th><th>类型</th><th>状态</th><th>创建时间</th><th>完成时间</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="task in exportsList" :key="task.id">
                <td class="mono">{{ task.taskNo }}</td><td>{{ task.exportType }}</td><td><span class="status-badge" :data-status="task.status">{{ task.status }}</span></td><td>{{ formatDate(task.createdAt) }}</td><td>{{ formatDate(task.completedAt) }}</td>
                <td><button v-if="task.status === 'SUCCEEDED'" class="text-button" type="button" @click="downloadExport(task)"><Download :size="15" /> 下载</button><span v-else-if="task.status === 'FAILED'" class="error-text">{{ task.errorMessage }}</span><span v-else>处理中</span></td>
              </tr>
              <tr v-if="!exportsList.length"><td colspan="6" class="empty-state">尚未创建导出任务</td></tr>
            </tbody>
          </table>
        </section>
      </section>
    </section>

    <div v-if="approveDialog.open" class="modal-backdrop" @click.self="approveDialog.open = false">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="approval-title">
        <div class="modal-heading"><h2 id="approval-title">{{ approveDialog.action === "approve" ? "同意审批" : "驳回审批" }}</h2><button class="icon-button" type="button" title="关闭" @click="approveDialog.open = false"><X :size="18" /></button></div>
        <p>{{ approveDialog.task?.applicationTitle || approveDialog.task?.applicationNo }}</p>
        <label>处理意见<textarea v-model.trim="approveDialog.comment" :required="approveDialog.action === 'reject'" rows="4" placeholder="填写审批意见"></textarea></label>
        <div class="modal-actions"><button class="secondary-button" type="button" @click="approveDialog.open = false">取消</button><button class="primary-button" type="button" @click="submitApproval">{{ approveDialog.action === "approve" ? "确认同意" : "确认驳回" }}</button></div>
      </section>
    </div>
  </main>
</template>
