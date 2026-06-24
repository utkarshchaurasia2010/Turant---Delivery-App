package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.Merchant
import com.example.data.Order
import com.example.data.Product
import com.example.data.TurantRepository
import com.example.data.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PaymentState {
    object Idle : PaymentState
    object Processing : PaymentState
    object Success : PaymentState
    data class Failure(val message: String) : PaymentState
}

class TurantViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TurantRepository.getInstance(application)

    // Current logged in user
    val currentUser: StateFlow<User?> = repository.currentUser

    // All products list
    val products: StateFlow<List<Product>> = repository.products

    // All orders
    val orders: StateFlow<List<Order>> = repository.orders

    // Shopping Cart
    val cart: StateFlow<List<CartItem>> = repository.cart

    // Custom onboarded merchants list
    val onboardedMerchants: StateFlow<List<Merchant>> = repository.onboardedMerchants

    // Sound alert trigger flow (for new orders in merchant view)
    val soundAlertTrigger: StateFlow<Boolean> = repository.soundAlertTrigger

    // Search query & selected category
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Filtered products list for Customers
    private val _selectedMerchant = MutableStateFlow<Merchant?>(null)
    val selectedMerchant: StateFlow<Merchant?> = _selectedMerchant.asStateFlow()

    // Voice search simulation state
    private val _isVoiceSearching = MutableStateFlow(false)
    val isVoiceSearching: StateFlow<Boolean> = _isVoiceSearching.asStateFlow()

    // Payment screen state
    private val _paymentState = MutableStateFlow<PaymentState>(PaymentState.Idle)
    val paymentState: StateFlow<PaymentState> = _paymentState.asStateFlow()

    // Active order being tracked by customer
    private val _trackedOrderId = MutableStateFlow<String?>(null)
    val trackedOrderId: StateFlow<String?> = _trackedOrderId.asStateFlow()

    // Delivery limit calculation: restricts checkout if selected merchant distance > 4.0km
    val isCheckoutAllowed: StateFlow<Boolean> = _selectedMerchant.map { merchant ->
        merchant == null || merchant.distanceKm <= 4.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Cart total amount calculation
    val cartSubtotal: StateFlow<Double> = cart.map { items ->
        items.sumOf { it.product.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val deliveryFee = 10.0

    val cartTotal: StateFlow<Double> = combine(cartSubtotal, isCheckoutAllowed) { subtotal, allowed ->
        if (subtotal > 0 && allowed) subtotal + deliveryFee else subtotal
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Dynamic metrics for Central Admin
    val adminMetrics = combine(orders, onboardedMerchants) { ordersList, merchantsList ->
        val totalRevenue = ordersList.filter { it.deliveryStatus == "delivered" || it.paymentStatus != "pending" }
            .sumOf { it.totalAmount }
        val activeDeliveries = ordersList.count { it.deliveryStatus != "delivered" }
        val activeVillages = merchantsList.map { it.village }.distinct().size
        val pendingShopApprovals = merchantsList.count { !it.approved }
        
        AdminStats(
            totalRevenue = totalRevenue,
            activeDeliveries = activeDeliveries,
            totalVillages = activeVillages,
            pendingApprovals = pendingShopApprovals
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminStats())

    // Simulated Voice Search
    fun simulateVoiceSearch() {
        viewModelScope.launch {
            _isVoiceSearching.value = true
            delay(1500) // Simulated processing time
            val phrases = listOf("Doodh aur bread", "Aloo tamatar", "Paracetamol", "Mustard oil", "Surf Excel")
            _searchQuery.value = phrases.random()
            _isVoiceSearching.value = false
        }
    }

    // Auth flows
    fun register(phone: String, name: String, village: String, role: String, pass: String): Boolean {
        val uid = "UID-" + phone.takeLast(4) + "-" + (1000..9999).random()
        val coords = when (village) {
            "Durgapur Village" -> "23.4123, 87.5234"
            "Rampur Chauraha" -> "23.4215, 87.5312"
            "Gopalpur Outskirts" -> "23.4502, 87.5122"
            else -> "23.4155, 87.5245"
        }
        val user = User(
            uid = uid,
            phoneNumber = phone,
            role = role,
            name = name,
            villageAddress = village,
            savedCoordinates = coords,
            passwordHash = pass
        )
        return repository.registerUser(user)
    }

    fun login(phone: String, pass: String): Boolean {
        return repository.loginUser(phone, pass) != null
    }

    fun selectRole(role: String) {
        val current = currentUser.value
        if (current != null) {
            repository.saveUser(current.copy(role = role))
        }
    }

    fun logout() {
        repository.logout()
        _selectedMerchant.value = null
        _trackedOrderId.value = null
        _selectedCategory.value = null
        _searchQuery.value = ""
    }

    // Customer operations
    fun selectMerchant(merchant: Merchant?) {
        _selectedMerchant.value = merchant
        _selectedCategory.value = null // reset category filter
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addToCart(product: Product) {
        repository.addToCart(product)
    }

    fun removeFromCart(product: Product) {
        repository.removeFromCart(product)
    }

    fun clearCart() {
        repository.clearCart()
    }

    fun startCheckout(paymentMethod: String) {
        val currentCart = cart.value
        if (currentCart.isEmpty()) return
        
        val resolvedMerchant = _selectedMerchant.value ?: onboardedMerchants.value.find { it.id == currentCart.first().product.merchantId } ?: return
        val total = cartTotal.value
        
        viewModelScope.launch {
            _paymentState.value = PaymentState.Processing
            delay(2000) // Simulate UPI/Razorpay payment processing gate
            
            // Simulating occasional failures if it's UPI for test purposes
            if (paymentMethod == "UPI" && (1..10).random() == 1) {
                _paymentState.value = PaymentState.Failure("UPI Server Pin Timeout / बैंक सर्वर उत्तर नहीं दे रहा।")
            } else {
                val order = repository.placeOrder(
                    merchantId = resolvedMerchant.id,
                    merchantName = resolvedMerchant.name,
                    paymentMethod = paymentMethod,
                    totalAmt = total
                )
                if (order != null) {
                    _paymentState.value = PaymentState.Success
                    _trackedOrderId.value = order.orderId
                } else {
                    _paymentState.value = PaymentState.Failure("Order placement failed / ऑर्डर पूरा नहीं हो सका।")
                }
            }
        }
    }

    fun resetPaymentState() {
        _paymentState.value = PaymentState.Idle
    }

    fun setTrackedOrder(orderId: String?) {
        _trackedOrderId.value = orderId
    }

    // Interactive tracking progress simulation (Step-by-step progress controls for customer testing!)
    fun advanceDeliveryStatus(orderId: String) {
        val order = orders.value.find { it.orderId == orderId } ?: return
        val nextStatus = when (order.deliveryStatus) {
            "confirmed" -> "packing"
            "packing" -> "out_for_delivery"
            "out_for_delivery" -> "delivered"
            else -> "delivered"
        }
        repository.updateOrderStatus(orderId, nextStatus)
    }

    // Merchant operations
    fun dismissMerchantNotification() {
        repository.dismissSoundAlert()
    }

    fun updateProductStock(productId: String, price: Double, inStock: Boolean) {
        val statusStr = if (inStock) "in_stock" else "out_of_stock"
        repository.updateProductByMerchant(productId, price, statusStr)
    }

    fun updateMerchantOrderStatus(orderId: String, status: String) {
        repository.updateOrderStatus(orderId, status)
    }

    // Admin operations
    fun approveShop(merchantId: String) {
        repository.approveMerchant(merchantId)
    }
}

data class AdminStats(
    val totalRevenue: Double = 0.0,
    val activeDeliveries: Int = 0,
    val totalVillages: Int = 0,
    val pendingApprovals: Int = 0
)
