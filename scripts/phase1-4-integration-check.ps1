param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$suffix = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()

function Invoke-EnterpriseApi {
    param(
        [Parameter(Mandatory)] [string]$Method,
        [Parameter(Mandatory)] [string]$Path,
        [object]$Body,
        [string]$IdempotencyKey
    )

    $headers = @{}
    if ($script:accessToken) {
        $headers["Authorization"] = "Bearer $script:accessToken"
    }
    if ($IdempotencyKey) {
        $headers["Idempotency-Key"] = $IdempotencyKey
    }

    $request = @{
        Method = $Method
        Uri = "$BaseUrl$Path"
        Headers = $headers
        ContentType = "application/json"
    }
    if ($null -ne $Body) {
        $request["Body"] = $Body | ConvertTo-Json -Depth 10 -Compress
    }

    $response = Invoke-RestMethod @request
    if ($response.code -ne "0") {
        throw "API $Method $Path failed: $($response.code) $($response.message)"
    }
    return $response.data
}

function New-Workflow {
    param([Parameter(Mandatory)] [string]$BusinessType)

    $workflow = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/workflow/definitions" -IdempotencyKey "workflow-$BusinessType-$suffix" -Body @{
        definitionCode = "CHECK_$BusinessType`_$suffix"
        definitionName = "Integration $BusinessType workflow"
        businessType = $BusinessType
        description = "Automated phase 1-4 verification workflow"
        nodes = @(
            @{
                nodeCode = "ADMIN_APPROVE"
                nodeName = "Administrator approval"
                nodeType = "APPROVAL"
                sequenceNo = 1
                assigneeType = "USER"
                assigneeValue = "$($script:userId)"
            },
            @{
                nodeCode = "END"
                nodeName = "Complete"
                nodeType = "END"
                sequenceNo = 2
            }
        )
    }
    return Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/workflow/definitions/$($workflow.id)/publish" -IdempotencyKey "workflow-publish-$BusinessType-$suffix"
}

function New-DraftApplication {
    param(
        [Parameter(Mandatory)] [string]$Type,
        [Parameter(Mandatory)] [string]$Title,
        [Parameter(Mandatory)] [decimal]$Amount
    )

    return Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/applications" -IdempotencyKey "application-$Type-$suffix" -Body @{
        type = $Type
        title = $Title
        amount = $Amount
        currency = "CNY"
        businessData = '{"source":"phase-1-4-integration-check"}'
        attachmentFileIds = @()
    }
}

function Submit-AndApprove {
    param([Parameter(Mandatory)] [long]$ApplicationId)

    Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/applications/$ApplicationId/submit" -IdempotencyKey "submit-$ApplicationId-$suffix" | Out-Null
    $todo = Invoke-EnterpriseApi -Method "GET" -Path "/api/v1/approvals/todo?page=1&size=100"
    $task = @($todo.records | Where-Object { $_.applicationId -eq $ApplicationId }) | Select-Object -First 1
    if ($null -eq $task) {
        throw "No approval task found for application $ApplicationId"
    }
    Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/approvals/$($task.id)/approve" -IdempotencyKey "approve-$($task.id)-$suffix" -Body @{
        comment = "Automated integration approval"
    } | Out-Null
}

$login = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/auth/login" -Body @{
    username = "admin"
    password = "Admin@123456"
    deviceInfo = "phase-1-4-integration-check"
}
$accessToken = $login.accessToken
$userId = [long]$login.userId
$me = Invoke-EnterpriseApi -Method "GET" -Path "/api/v1/auth/me"

New-Workflow -BusinessType "EXPENSE" | Out-Null
New-Workflow -BusinessType "ASSET" | Out-Null
New-Workflow -BusinessType "CONTRACT" | Out-Null

$expenseApplication = New-DraftApplication -Type "EXPENSE" -Title "Integration expense $suffix" -Amount 100.00
$expense = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/expenses" -IdempotencyKey "expense-$suffix" -Body @{
    applicationId = $expenseApplication.id
    expenseType = "TRAVEL"
    totalAmount = 100.00
    currency = "CNY"
    items = @(
        @{
            expenseDate = "2026-08-25"
            categoryCode = "TRAVEL"
            description = "Integration test travel expense"
            amount = 100.00
        }
    )
}
Submit-AndApprove -ApplicationId $expenseApplication.id
$reimbursedExpense = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/expenses/$($expense.id)/finance-process" -IdempotencyKey "expense-finance-$suffix"

$assetApplication = New-DraftApplication -Type "ASSET" -Title "Integration asset $suffix" -Amount 500.00
Submit-AndApprove -ApplicationId $assetApplication.id
$assetRequest = @{
    assetName = "Integration laptop $suffix"
    categoryCode = "LAPTOP"
    serialNo = "CHECK-$suffix"
    purchaseAmount = 5000.00
    purchaseDate = "2026-08-25"
    location = "Integration Lab"
}
$asset = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/assets" -IdempotencyKey "asset-create-$suffix" -Body $assetRequest
$duplicateAsset = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/assets" -IdempotencyKey "asset-create-$suffix" -Body $assetRequest
if ($asset.id -ne $duplicateAsset.id) {
    throw "Idempotency-Key did not return the original asset response"
}
$assignedAsset = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/assets/$($asset.id)/assign" -IdempotencyKey "asset-assign-$suffix" -Body @{
    toUserId = $userId
    applicationId = $assetApplication.id
    expectedReturnDate = "2026-09-25"
    reason = "Integration asset assignment"
}

$contractApplication = New-DraftApplication -Type "CONTRACT" -Title "Integration contract $suffix" -Amount 1000.00
Submit-AndApprove -ApplicationId $contractApplication.id
$contract = Invoke-EnterpriseApi -Method "POST" -Path "/api/v1/contracts" -IdempotencyKey "contract-create-$suffix" -Body @{
    name = "Integration contract $suffix"
    contractType = "SERVICE"
    partyA = "EnterpriseHub"
    partyB = "Integration Supplier"
    amount = 1000.00
    currency = "CNY"
    startDate = "2026-08-25"
    endDate = "2027-08-25"
    applicationId = $contractApplication.id
    contentSummary = "Automated integration contract"
}
$activeContract = Invoke-EnterpriseApi -Method "PATCH" -Path "/api/v1/contracts/$($contract.id)/status" -IdempotencyKey "contract-activate-$suffix" -Body @{
    status = "ACTIVE"
}

[pscustomobject]@{
    userId = $me.id
    expenseApplicationId = $expenseApplication.id
    expenseStatus = $reimbursedExpense.financeStatus
    assetApplicationId = $assetApplication.id
    assetId = $assignedAsset.id
    assetStatus = $assignedAsset.status
    contractApplicationId = $contractApplication.id
    contractId = $activeContract.id
    contractStatus = $activeContract.status
} | ConvertTo-Json
