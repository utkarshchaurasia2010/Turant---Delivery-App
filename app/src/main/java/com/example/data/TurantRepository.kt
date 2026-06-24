package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

// Data Schemas matching Firestore requirements
data class User(
    val uid: String,
    val phoneNumber: String,
    val role: String, // "customer", "merchant", "admin"
    val name: String,
    val villageAddress: String,
    val savedCoordinates: String,
    val passwordHash: String = ""
)

data class Product(
    val productId: String,
    val name: String,
    val regionalName: String, // Hindi / Hinglish phonetics
    val price: Double,
    val category: String, // "Ration", "Dawa", "Doodh-Subzi", "Ghar ka Samaan"
    val imageUrl: String, // Drawable resource identifier or placeholder string
    val status: String, // "in_stock", "out_of_stock"
    val merchantId: String
)

data class CartItem(
    val product: Product,
    var quantity: Int
)

data class Order(
    val orderId: String,
    val customerId: String,
    val merchantId: String,
    val merchantName: String,
    val items: List<CartItem>,
    val totalAmount: Double,
    val paymentStatus: String, // "pending", "paid_upi", "cod"
    val deliveryStatus: String, // "confirmed", "packing", "out_for_delivery", "delivered"
    val timestamp: Long = System.currentTimeMillis()
)

data class Merchant(
    val id: String,
    val name: String,
    val ownerName: String,
    val distanceKm: Double, // Calculated radius
    val village: String,
    val specialties: List<String>,
    val rating: Double,
    val imageUrl: String,
    val approved: Boolean = true
)

class TurantRepository private constructor(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("turant_prefs", Context.MODE_PRIVATE)

    // Preloaded list of shops (Merchants) representing hyper-local radius
    val merchants = listOf(
        Merchant("merch_verma", "Verma Kirana & General Store", "Rajesh Verma", 1.2, "Durgapur Village", listOf("Ration", "Ghar ka Samaan", "Doodh-Subzi"), 4.8, "shop_kirana"),
        Merchant("merch_arogya", "Arogya Medicals & Pharmacy", "Dr. Satish Kumar", 2.8, "Rampur Chauraha", listOf("Dawa", "Ghar ka Samaan"), 4.9, "shop_pharmacy"),
        Merchant("merch_shyam", "Shyam Dairy & Vegetable Corner", "Shyam Sundar", 4.5, "Gopalpur Outskirts", listOf("Doodh-Subzi", "Ration"), 4.3, "shop_dairy", approved = true),
        Merchant("merch_devi", "Devi General Goods (New)", "Devi Lal", 3.1, "Laxmipur Corner", listOf("Ghar ka Samaan"), 4.5, "shop_general", approved = false) // Unapproved to demonstrate Admin onboarding!
    )

    // Reactive StateFlows
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _soundAlertTrigger = MutableStateFlow<Boolean>(false)
    val soundAlertTrigger: StateFlow<Boolean> = _soundAlertTrigger.asStateFlow()

    private val _onboardedMerchants = MutableStateFlow<List<Merchant>>(emptyList())
    val onboardedMerchants: StateFlow<List<Merchant>> = _onboardedMerchants.asStateFlow()

    init {
        loadSession()
        loadProducts()
        loadOrders()
        _onboardedMerchants.value = merchants
    }

    private val gson = com.google.gson.Gson()
    
    private fun getRegisteredUsers(): MutableList<User> {
        val json = prefs.getString("registered_users", "[]")
        val type = object : com.google.gson.reflect.TypeToken<List<User>>() {}.type
        return gson.fromJson(json, type)
    }

    private fun saveRegisteredUsers(users: List<User>) {
        prefs.edit().putString("registered_users", gson.toJson(users)).apply()
    }

    fun registerUser(user: User): Boolean {
        val users = getRegisteredUsers()
        if (users.any { it.phoneNumber == user.phoneNumber }) return false
        users.add(user)
        saveRegisteredUsers(users)
        saveUser(user)
        return true
    }

    fun loginUser(phone: String, pass: String): User? {
        val users = getRegisteredUsers()
        val user = users.find { it.phoneNumber == phone && it.passwordHash == pass }
        if (user != null) {
            saveUser(user)
        }
        return user
    }

    private fun loadSession() {
        val uid = prefs.getString("user_uid", null)
        if (uid != null) {
            val phone = prefs.getString("user_phone", "") ?: ""
            val role = prefs.getString("user_role", "customer") ?: "customer"
            val name = prefs.getString("user_name", "") ?: ""
            val address = prefs.getString("user_address", "") ?: ""
            val coords = prefs.getString("user_coords", "23.4123, 87.5234") ?: "23.4123, 87.5234"
            _currentUser.value = User(uid, phone, role, name, address, coords)
        }
    }

    fun saveUser(user: User) {
        prefs.edit().apply {
            putString("user_uid", user.uid)
            putString("user_phone", user.phoneNumber)
            putString("user_role", user.role)
            putString("user_name", user.name)
            putString("user_address", user.villageAddress)
            putString("user_coords", user.savedCoordinates)
            apply()
        }
        _currentUser.value = user
    }

    fun logout() {
        prefs.edit().apply {
            remove("user_uid")
            remove("user_phone")
            remove("user_role")
            remove("user_name")
            remove("user_address")
            remove("user_coords")
            apply()
        }
        _currentUser.value = null
        _cart.value = emptyList()
    }

    private fun loadProducts() {
        // Prepopulate with a rich product list for each merchant if database is fresh
        val list = mutableListOf<Product>()
        
        // Verma Kirana (Ration, Ghar ka Samaan, Doodh-Subzi)
        list.add(Product("v1", "Aashirvaad Atta (5kg)", "Aashirvaad Atta / आटा (5 किलो)", 210.0, "Ration", "atta", "in_stock", "merch_verma"))
        list.add(Product("v2", "Fortune Mustard Oil (1L)", "Fortune Sarso Tel / सरसों तेल (1L)", 165.0, "Ration", "oil", "in_stock", "merch_verma"))
        list.add(Product("v3", "Tata Salt (1kg)", "Tata Namak / टाटा नमक (1 किलो)", 28.0, "Ration", "salt", "in_stock", "merch_verma"))
        list.add(Product("v4", "Toor Dal (1kg)", "Arhar Dal / अरहर दाल (1 किलो)", 140.0, "Ration", "dal", "in_stock", "merch_verma"))
        list.add(Product("v5", "Lifebuoy Soap (125g)", "Lifebuoy Sabun / लाइफबॉय साबun", 22.0, "Ghar ka Samaan", "soap", "in_stock", "merch_verma"))
        list.add(Product("v6", "Surf Excel Powder (500g)", "Surf Excel / सर्फ एक्सेल पाउडर", 75.0, "Ghar ka Samaan", "detergent", "in_stock", "merch_verma"))
        list.add(Product("v7", "Matchbox Pack (10 units)", "Machis Box / माचिस पैकेट", 10.0, "Ghar ka Samaan", "matchbox", "in_stock", "merch_verma"))
        list.add(Product("v8", "Amul Butter (100g)", "Amul Makkhan / अमूल मक्खन", 56.0, "Doodh-Subzi", "butter", "out_of_stock", "merch_verma"))

        // Arogya Medicals (Dawa, Ghar ka Samaan)
        list.add(Product("a1", "Paracetamol 650mg (15 Tab)", "Dard & Bukhar Dawa / बुखार गोली", 30.0, "Dawa", "paracetamol", "in_stock", "merch_arogya"))
        list.add(Product("a2", "Vicks Vaporub (25g)", "Vicks Balm / सर्दी-खांसी बाम", 45.0, "Dawa", "vicks", "in_stock", "merch_arogya"))
        list.add(Product("a3", "Band-Aid Strip (Pack of 5)", "Band-Aid / पट्टी स्ट्रिप", 10.0, "Dawa", "bandaid", "in_stock", "merch_arogya"))
        list.add(Product("a4", "Dettol Liquid Antiseptic", "Dettol Pani / डेटॉल लिक्विड", 60.0, "Dawa", "dettol", "in_stock", "merch_arogya"))
        list.add(Product("a5", "Cough Syrup (100ml)", "Khansi Dawai / खांसी सिरप", 85.0, "Dawa", "cough_syrup", "in_stock", "merch_arogya"))

        // Shyam Dairy (Doodh-Subzi, Ration)
        list.add(Product("s1", "Amul Taaza Milk (1L)", "Amul Doodh / अमूल ताज़ा दूध", 66.0, "Doodh-Subzi", "milk", "in_stock", "merch_shyam"))
        list.add(Product("s2", "Fresh Green Peas (1kg)", "Hari Matar / हरी मटर (1 किलो)", 50.0, "Doodh-Subzi", "peas", "in_stock", "merch_shyam"))
        list.add(Product("s3", "Fresh Potatoes (1kg)", "Naye Aloo / आलू (1 किलो)", 25.0, "Doodh-Subzi", "potato", "in_stock", "merch_shyam"))
        list.add(Product("s4", "Fresh Onions (1kg)", "Lal Pyaj / लाल प्याज (1 किलो)", 35.0, "Doodh-Subzi", "onion", "in_stock", "merch_shyam"))

        // Overwrite or restore custom store products edited by shopkeepers
        val savedCount = prefs.getInt("prod_count", 0)
        if (savedCount > 0) {
            for (i in 0 until savedCount) {
                val pid = prefs.getString("p_id_$i", "") ?: ""
                val price = prefs.getFloat("p_price_$i", 0f).toDouble()
                val status = prefs.getString("p_status_$i", "in_stock") ?: "in_stock"
                
                // Update corresponding product in prepopulated list
                val idx = list.indexOfFirst { it.productId == pid }
                if (idx != -1) {
                    list[idx] = list[idx].copy(price = price, status = status)
                }
            }
        }
        _products.value = list
    }

    fun updateProductByMerchant(productId: String, price: Double, status: String) {
        val currentList = _products.value.toMutableList()
        val index = currentList.indexOfFirst { it.productId == productId }
        if (index != -1) {
            currentList[index] = currentList[index].copy(price = price, status = status)
            _products.value = currentList
            
            // Persist the merchant catalog update
            var savedCount = prefs.getInt("prod_count", 0)
            var targetIndex = -1
            for (i in 0 until savedCount) {
                if (prefs.getString("p_id_$i", "") == productId) {
                    targetIndex = i
                    break
                }
            }
            if (targetIndex == -1) {
                targetIndex = savedCount
                prefs.edit().putInt("prod_count", savedCount + 1).apply()
            }
            
            prefs.edit().apply {
                putString("p_id_$targetIndex", productId)
                putFloat("p_price_$targetIndex", price.toFloat())
                putString("p_status_$targetIndex", status)
                apply()
            }
        }
    }

    private fun loadOrders() {
        val list = mutableListOf<Order>()
        val count = prefs.getInt("order_count", 0)
        for (i in 0 until count) {
            val orderId = prefs.getString("o_id_$i", "") ?: ""
            val custId = prefs.getString("o_cust_$i", "") ?: ""
            val merchId = prefs.getString("o_merch_$i", "") ?: ""
            val merchName = prefs.getString("o_merch_name_$i", "") ?: ""
            val amount = prefs.getFloat("o_amt_$i", 0f).toDouble()
            val payStatus = prefs.getString("o_pay_status_$i", "pending") ?: "pending"
            val delStatus = prefs.getString("o_del_status_$i", "confirmed") ?: "confirmed"
            val timestamp = prefs.getLong("o_time_$i", 0)
            
            // Reconstruct simple items using product data
            val itemsCount = prefs.getInt("o_items_count_$i", 0)
            val itemsList = mutableListOf<CartItem>()
            for (j in 0 until itemsCount) {
                val pid = prefs.getString("o_item_pid_${i}_$j", "") ?: ""
                val qty = prefs.getInt("o_item_qty_${i}_$j", 1)
                
                // Lookup product
                val p = _products.value.find { it.productId == pid }
                if (p != null) {
                    itemsList.add(CartItem(p, qty))
                }
            }
            
            list.add(Order(orderId, custId, merchId, merchName, itemsList, amount, payStatus, delStatus, timestamp))
        }
        _orders.value = list.sortedByDescending { it.timestamp }
    }

    fun placeOrder(merchantId: String, merchantName: String, paymentMethod: String, totalAmt: Double): Order? {
        val cust = _currentUser.value ?: return null
        val itemsInCart = _cart.value.toList()
        if (itemsInCart.isEmpty()) return null

        val orderId = "TRNT-" + UUID.randomUUID().toString().take(6).uppercase()
        val newOrder = Order(
            orderId = orderId,
            customerId = cust.uid,
            merchantId = merchantId,
            merchantName = merchantName,
            items = itemsInCart,
            totalAmount = totalAmt,
            paymentStatus = if (paymentMethod == "COD") "cod" else "paid_upi",
            deliveryStatus = "confirmed",
            timestamp = System.currentTimeMillis()
        )

        // Save order locally
        val list = _orders.value.toMutableList()
        list.add(0, newOrder)
        _orders.value = list

        val count = prefs.getInt("order_count", 0)
        prefs.edit().apply {
            putInt("order_count", count + 1)
            putString("o_id_$count", orderId)
            putString("o_cust_$count", cust.uid)
            putString("o_merch_$count", merchantId)
            putString("o_merch_name_$count", merchantName)
            putFloat("o_amt_$count", totalAmt.toFloat())
            putString("o_pay_status_$count", newOrder.paymentStatus)
            putString("o_del_status_$count", newOrder.deliveryStatus)
            putLong("o_time_$count", newOrder.timestamp)
            putInt("o_items_count_$count", itemsInCart.size)
            
            for (j in itemsInCart.indices) {
                putString("o_item_pid_${count}_$j", itemsInCart[j].product.productId)
                putInt("o_item_qty_${count}_$j", itemsInCart[j].quantity)
            }
            apply()
        }

        // Clear cart
        _cart.value = emptyList()

        // Trigger notification sound / visual alert for merchant
        _soundAlertTrigger.value = true

        return newOrder
    }

    fun updateOrderStatus(orderId: String, nextStatus: String) {
        val list = _orders.value.toMutableList()
        val index = list.indexOfFirst { it.orderId == orderId }
        if (index != -1) {
            val updated = list[index].copy(deliveryStatus = nextStatus)
            list[index] = updated
            _orders.value = list

            // Update persisted preferences
            val count = prefs.getInt("order_count", 0)
            for (i in 0 until count) {
                if (prefs.getString("o_id_$i", "") == orderId) {
                    prefs.edit().putString("o_del_status_$i", nextStatus).apply()
                    break
                }
            }
        }
    }

    fun dismissSoundAlert() {
        _soundAlertTrigger.value = false
    }

    fun approveMerchant(merchantId: String) {
        val updatedList = _onboardedMerchants.value.map {
            if (it.id == merchantId) it.copy(approved = true) else it
        }
        _onboardedMerchants.value = updatedList
    }

    // Cart management
    fun addToCart(product: Product) {
        val current = _cart.value.toMutableList()
        val existing = current.find { it.product.productId == product.productId }
        if (existing != null) {
            existing.quantity += 1
        } else {
            current.add(CartItem(product, 1))
        }
        _cart.value = current
    }

    fun removeFromCart(product: Product) {
        val current = _cart.value.toMutableList()
        val existing = current.find { it.product.productId == product.productId }
        if (existing != null) {
            if (existing.quantity > 1) {
                existing.quantity -= 1
            } else {
                current.remove(existing)
            }
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    companion object {
        @Volatile
        private var INSTANCE: TurantRepository? = null

        fun getInstance(context: Context): TurantRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = TurantRepository(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
