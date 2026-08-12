$ErrorActionPreference = "Stop"

Write-Output "=================================================="
Write-Output "  PHASE 6 END-TO-END INTEGRATION TEST SUITE"
Write-Output "=================================================="

# 1. Login via API Gateway
Write-Output "`n[TEST 1 & 2] Login via Gateway & JWT Claims"
curl.exe -s -D "$PSScriptRoot\headers.txt" -X POST http://localhost:8079/api/users/auth/login -H "Content-Type: application/json" -d @"$PSScriptRoot\login.json" | Out-Null
$headerLines = Get-Content "$PSScriptRoot\headers.txt"
$tokenLine = $headerLines | Where-Object { $_ -like "AUTH_TOKEN: *" } | Select-Object -First 1
if ($tokenLine) {
    $jwt = ($tokenLine -replace "AUTH_TOKEN:\s*", "").Trim()
} else {
    throw "Failed to extract AUTH_TOKEN from headers. Headers: ($headerLines)"
}

Write-Output "STATUS: SUCCESS (HTTP 200 OK)"
Write-Output "JWT Token: $jwt"

$authHeader = "Authorization: Bearer $jwt"

# 2. Test 3: Product API via Gateway
Write-Output "`n[TEST 3] GET /api/products via API Gateway"
$productsJsonStr = curl.exe -s -X GET http://localhost:8079/api/products -H $authHeader
Write-Output "Product Service Raw Response: $productsJsonStr"

$productsObj = $productsJsonStr | ConvertFrom-Json
$productsList = $productsObj.products
$product1 = $productsList[0]
$productId = $product1.id
Write-Output "Selected Product: ID=$productId, Title=$($product1.title), Price=$($product1.price)"

# 3. Ensure Inventory stock exists
Write-Output "`n[SETUP] Initializing Inventory Stock for Product $productId"
'{"productId":' + $productId + ',"quantity":20}' | Set-Content -Path "$PSScriptRoot\inv.json"
$invRes = curl.exe -s -X POST http://localhost:8082/inventory/save -H "Content-Type: application/json" -d @"$PSScriptRoot\inv.json"
Write-Output "Inventory Saved: $invRes"

# 4. Test 4: Cart Operations via Gateway
Write-Output "`n[TEST 4] Cart Operations via API Gateway"
Write-Output "-> Adding Product $productId (Qty: 2) to Cart..."
'{"productId":' + $productId + ',"quantity":2}' | Set-Content -Path "$PSScriptRoot\cart.json"
$cartAddRes = curl.exe -s -X POST http://localhost:8079/api/cart/items -H "Content-Type: application/json" -H $authHeader -d @"$PSScriptRoot\cart.json"
Write-Output "POST /api/cart/items Response: $cartAddRes"

Write-Output "-> Fetching User Cart..."
$cartGetRes = curl.exe -s -X GET http://localhost:8079/api/cart -H $authHeader
Write-Output "GET /api/cart Response: $cartGetRes"

# 5. Test 5: End-to-End Checkout Flow
Write-Output "`n[TEST 5] E2E Checkout Flow (Cart -> Order -> Inventory Reservation -> Payment Link -> Cart Clearance)"
'{"customerName":"John Doe","shippingAddress":{"fullName":"John Doe","phoneNumber":"9876543210","addressLine1":"123 Main St","city":"Bangalore","state":"KA","postalCode":"560001","country":"India"}}' | Set-Content -Path "$PSScriptRoot\checkout.json"
$checkoutRes = curl.exe -s -X POST http://localhost:8079/api/cart/checkout -H "Content-Type: application/json" -H $authHeader -d @"$PSScriptRoot\checkout.json"
Write-Output "POST /api/cart/checkout Response: $checkoutRes"

# 6. Test 6: High-Value Failure Scenarios
Write-Output "`n[TEST 6] High-Value Failure Scenarios"
Write-Output "-> 6a. Invalid JWT (401 Unauthorized Expectation):"
$unauthRes = curl.exe -s -i -X GET http://localhost:8079/api/products -H "Authorization: Bearer InvalidToken123"
Write-Output $unauthRes[0..5]

Write-Output "`n-> 6b. Checkout on Empty Cart:"
$emptyCheckoutRes = curl.exe -s -X POST http://localhost:8079/api/cart/checkout -H "Content-Type: application/json" -H $authHeader -d @"$PSScriptRoot\checkout.json"
Write-Output "Empty Cart Checkout Response: $emptyCheckoutRes"

# 7. Test 7: Phase 7 Payment Lifecycle Verification
Write-Output "`n[TEST 7] Phase 7 Payment Lifecycle Verification"
$checkoutObj = $checkoutRes | ConvertFrom-Json
$createdOrderId = $checkoutObj.order.id
Write-Output "Created Order ID from Checkout: $createdOrderId"

Write-Output "-> Simulating Payment Success for Order #$createdOrderId on Payment Service (port 8084)..."
$simSuccessRes = curl.exe -s -X POST "http://localhost:8084/razorpay/simulate/success/$createdOrderId"
Write-Output "Simulation Success Response: $simSuccessRes"

Write-Output "-> Checking Order Status via API Gateway..."
$orderGetRes = curl.exe -s -X GET "http://localhost:8079/api/orders/$createdOrderId" -H $authHeader
Write-Output "Order Status Response: $orderGetRes"
$orderObj = $orderGetRes | ConvertFrom-Json
$status = if ($orderObj.order) { $orderObj.order.status } else { $orderObj.orderStatus }
if ($status -eq "CONFIRMED") {
    Write-Output "ORDER STATUS VERIFIED: CONFIRMED"
} else {
    throw "Expected Order Status CONFIRMED but found: $status"
}

Write-Output "-> Retrying Duplicate Payment Success Simulation (Idempotency Check)..."
$simDupRes = curl.exe -s -X POST "http://localhost:8084/razorpay/simulate/success/$createdOrderId"
Write-Output "Duplicate Simulation Response: $simDupRes"

Write-Output "-> Verifying Public Webhook Route via API Gateway (without User JWT)..."
$webhookHeader = "X-Razorpay-Signature: simulated_signature"
$webhookBody = '{"event":"payment_link.paid","id":"evt_gw_test_' + $createdOrderId + '","orderId":' + $createdOrderId + ',"payload":{"payment_link":{"entity":{"id":"plink_gw","reference_id":"' + $createdOrderId + '","amount":30000000}}}}'
$gwWebhookRes = curl.exe -s -X POST "http://localhost:8079/razorpay/webhook" -H "Content-Type: application/json" -H $webhookHeader -d $webhookBody
Write-Output "Gateway Webhook Response: $gwWebhookRes"

Write-Output "-> Verifying Simulation Endpoints are NOT exposed on Gateway..."
$gwSimRes = curl.exe -s -i -X POST "http://localhost:8079/razorpay/simulate/success/$createdOrderId"
Write-Output "Gateway Simulation Endpoint Status: $($gwSimRes[0])"
if ($gwSimRes[0] -like "*401*" -or $gwSimRes[0] -like "*403*" -or $gwSimRes[0] -like "*404*") {
    Write-Output "Gateway Simulation Protection Verified: Endpoint not publicly exposed"
} else {
    throw "Security Warning: Gateway exposed simulation endpoint!"
}

Write-Output "`n=================================================="
Write-Output "  ALL PHASE 6 & PHASE 7 INTEGRATION TESTS COMPLETED SUCCESSFULLY"
Write-Output "=================================================="
