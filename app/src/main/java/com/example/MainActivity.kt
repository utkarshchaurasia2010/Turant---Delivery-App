package com.example

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    TurantAppContainer(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun TurantAppContainer(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val viewModel: TurantViewModel = viewModel()
    val currentUser by viewModel.currentUser.collectAsState()
    val soundAlert by viewModel.soundAlertTrigger.collectAsState()
    val context = LocalContext.current

    // Beep sound trigger for merchant notification
    LaunchedEffect(soundAlert) {
        if (soundAlert) {
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
            } catch (e: Exception) {
                // Safely fallback if audio stream is busy or uninitialized
            }
        }
    }

    // Direct routing based on login state
    LaunchedEffect(currentUser) {
        if (currentUser == null) {
            navController.navigate("auth") {
                popUpTo(0)
            }
        } else {
            val dest = when (currentUser?.role) {
                "customer" -> "customer_home"
                "merchant" -> "merchant_dashboard"
                "admin" -> "admin_panel"
                else -> "customer_home"
            }
            navController.navigate(dest) {
                popUpTo(0)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "auth",
            modifier = Modifier.fillMaxSize()
        ) {
            composable("auth") {
                AuthScreen(viewModel = viewModel)
            }
            composable("customer_home") {
                CustomerHomeScreen(viewModel = viewModel, navController = navController)
            }
            composable("customer_tracking") {
                CustomerTrackingScreen(viewModel = viewModel, navController = navController)
            }
            composable("merchant_dashboard") {
                MerchantDashboardScreen(viewModel = viewModel)
            }
            composable("admin_panel") {
                AdminPanelScreen(viewModel = viewModel)
            }
        }

        // Quick Swapper Floating Console - Perfect for demonstrating real-time roles
        if (currentUser != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
                    .zIndex(100f)
            ) {
                QuickSwitchConsole(
                    currentRole = currentUser?.role ?: "",
                    onSwitch = { targetRole ->
                        viewModel.selectRole(targetRole)
                        val route = when (targetRole) {
                            "customer" -> "customer_home"
                            "merchant" -> "merchant_dashboard"
                            "admin" -> "admin_panel"
                            else -> "customer_home"
                        }
                        navController.navigate(route) {
                            popUpTo(0)
                        }
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------
// QUICK SWITCH DEVELOPMENT CONSOLE
// ----------------------------------------------------
@Composable
fun QuickSwitchConsole(
    currentRole: String,
    onSwitch: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .testTag("quick_switch_console"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .animateContentSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.clickable { expanded = !expanded }
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Role Swapper",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Demo Switcher (भूमिका बदलें): ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = currentRole.uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = "Toggle swap panel",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    RoleBadgeButton(
                        label = "Grahak (Customer)",
                        active = currentRole == "customer",
                        onClick = {
                            onSwitch("customer")
                            expanded = false
                        }
                    )
                    RoleBadgeButton(
                        label = "Dukandar (Merchant)",
                        active = currentRole == "merchant",
                        onClick = {
                            onSwitch("merchant")
                            expanded = false
                        }
                    )
                    RoleBadgeButton(
                        label = "Admin (प्रबंधक)",
                        active = currentRole == "admin",
                        onClick = {
                            onSwitch("admin")
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RoleBadgeButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("role_btn_${label.take(4)}")
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// ----------------------------------------------------
// VECTOR BRAND LOGO COMPOSABLE
// ----------------------------------------------------
@Composable
fun TurantLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        
        // Circular leaf shape gradient background
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF2ECC71), Color(0xFF1E824C)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Draw modern leaf & fast-delivery streak combination
        val leafPath = Path().apply {
            moveTo(w * 0.35f, h * 0.65f)
            cubicTo(
                w * 0.35f, h * 0.35f,
                w * 0.55f, h * 0.25f,
                w * 0.75f, h * 0.30f
            )
            cubicTo(
                w * 0.70f, h * 0.55f,
                w * 0.55f, h * 0.70f,
                w * 0.35f, h * 0.65f
            )
        }
        drawPath(path = leafPath, color = Color.White)

        // Leaf center vein
        val veinPath = Path().apply {
            moveTo(w * 0.35f, h * 0.65f)
            quadraticTo(w * 0.55f, h * 0.50f, w * 0.72f, h * 0.32f)
        }
        drawPath(path = veinPath, color = Color(0xFF1E824C), style = Stroke(width = 4f))

        // Speedy delivery lines on the left side
        drawLine(
            color = Color.White,
            start = Offset(w * 0.15f, h * 0.40f),
            end = Offset(w * 0.32f, h * 0.40f),
            strokeWidth = 6f
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.10f, h * 0.50f),
            end = Offset(w * 0.28f, h * 0.50f),
            strokeWidth = 6f
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.18f, h * 0.60f),
            end = Offset(w * 0.30f, h * 0.60f),
            strokeWidth = 6f
        )
    }
}


// ----------------------------------------------------
// A. AUTH SCREEN (OTP VERIFICATION SYSTEM)
// ----------------------------------------------------
@Composable
fun AuthScreen(viewModel: TurantViewModel) {
    var authMode by remember { mutableStateOf("Login") } // "Login" or "Register"
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    
    // Register specific
    var name by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("Durgapur Village") }
    var role by remember { mutableStateOf("customer") } // "customer" or "merchant"

    var errorMsg by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(LightGreenBg, Color.White)
                )
            )
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
            .testTag("auth_screen_container")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Spacer(modifier = Modifier.height(30.dp))
            
            // Brand Logo
            TurantLogo(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(4.dp, CircleShape)
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "तुरंत / TURANT",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PrimaryGreen,
                fontFamily = FontFamily.SansSerif
            )
            Text(
                text = "देहाती इलाकों की सुपरफ़ास्ट डिलीवरी\nRural India's 10-Min Delivery",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = NeutralDark.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    
                    // Tabs
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { authMode = "Login"; errorMsg = "" }
                                .border(
                                    width = if (authMode == "Login") 2.dp else 1.dp,
                                    color = if (authMode == "Login") PrimaryGreen else Color.LightGray,
                                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                                )
                                .background(if (authMode == "Login") LightGreenBg else Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Login", fontWeight = FontWeight.Bold, color = if (authMode == "Login") DarkGreenAccent else Color.Gray)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { authMode = "Register"; errorMsg = "" }
                                .border(
                                    width = if (authMode == "Register") 2.dp else 1.dp,
                                    color = if (authMode == "Register") PrimaryGreen else Color.LightGray,
                                    shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                                )
                                .background(if (authMode == "Register") LightGreenBg else Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Register", fontWeight = FontWeight.Bold, color = if (authMode == "Register") DarkGreenAccent else Color.Gray)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))

                    if (authMode == "Register") {
                        // Role Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { role = "customer" }
                                    .border(
                                        width = if (role == "customer") 2.dp else 1.dp,
                                        color = if (role == "customer") PrimaryGreen else Color.LightGray,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (role == "customer") LightGreenBg else Color.White
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = if (role == "customer") PrimaryGreen else Color.Gray, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Grahak", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (role == "customer") DarkGreenAccent else Color.Gray)
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { role = "merchant" }
                                    .border(
                                        width = if (role == "merchant") 2.dp else 1.dp,
                                        color = if (role == "merchant") PrimaryGreen else Color.LightGray,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (role == "merchant") LightGreenBg else Color.White
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = if (role == "merchant") PrimaryGreen else Color.Gray, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Merchant", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (role == "merchant") DarkGreenAccent else Color.Gray)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; errorMsg = "" },
                            label = { Text("Name") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = PrimaryGreen) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Common Phone
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            if (it.all { char -> char.isDigit() } && it.length <= 10) {
                                phone = it; errorMsg = ""
                            }
                        },
                        label = { Text("Mobile Number") },
                        leadingIcon = { Icon(Icons.Default.Phone, null, tint = PrimaryGreen) },
                        prefix = { Text("+91 ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (authMode == "Register") {
                        Text(
                            text = "Select Village Address",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeutralDark.copy(alpha = 0.7f),
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        val villages = listOf("Durgapur Village", "Rampur Chauraha", "Gopalpur Outskirts")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            villages.forEach { v ->
                                FilterChip(
                                    selected = village == v,
                                    onClick = { village = v },
                                    label = { Text(v, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimaryGreen,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Password
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = "" },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = PrimaryGreen) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen, focusedLabelColor = PrimaryGreen)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (errorMsg.isNotEmpty()) {
                        Text(errorMsg, color = WarningRed, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            if (phone.length < 10) {
                                errorMsg = "Enter 10 digit mobile number"
                                return@Button
                            }
                            if (password.isEmpty()) {
                                errorMsg = "Enter password"
                                return@Button
                            }
                            if (authMode == "Register") {
                                if (name.trim().isEmpty()) {
                                    errorMsg = "Name is required"
                                    return@Button
                                }
                                val success = viewModel.register(phone, name, village, role, password)
                                if (!success) {
                                    errorMsg = "Number already registered. Please Login."
                                }
                            } else {
                                val success = viewModel.login(phone, password)
                                if (!success) {
                                    errorMsg = "Invalid mobile number or password."
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Text(if (authMode == "Login") "Login" else "Register", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ----------------------------------------------------
// B. CUSTOMER HOME SCREEN (BLINKIT RADIAL HUB)
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
    viewModel: TurantViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val products by viewModel.products.collectAsState()
    val cart by viewModel.cart.collectAsState()
    val cartSubtotal by viewModel.cartSubtotal.collectAsState()
    val cartTotal by viewModel.cartTotal.collectAsState()
    val isCheckoutAllowed by viewModel.isCheckoutAllowed.collectAsState()
    val selectedMerchant by viewModel.selectedMerchant.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isVoiceSearching by viewModel.isVoiceSearching.collectAsState()
    val paymentState by viewModel.paymentState.collectAsState()
    val onboardedMerchants by viewModel.onboardedMerchants.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val trackedOrderId by viewModel.trackedOrderId.collectAsState()

    val deliveryFee = viewModel.deliveryFee
    var showCartSheet by remember { mutableStateOf(false) }
    var selectedPaymentMethod by remember { mutableStateOf("COD") } // COD or UPI

    // Filter products based on search, shop, category
    val filteredProducts = products.filter { prod ->
        val matchesMerchant = selectedMerchant == null || prod.merchantId == selectedMerchant?.id
        val matchesCategory = selectedCategory == null || prod.category == selectedCategory
        val matchesSearch = searchQuery.isEmpty() || 
                prod.name.contains(searchQuery, ignoreCase = true) || 
                prod.regionalName.contains(searchQuery, ignoreCase = true)
        matchesMerchant && matchesCategory && matchesSearch
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(PrimaryGreen)
                    .shadow(6.dp, shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .padding(bottom = 16.dp)
            ) {
                // Top Address Block
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Location",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Aapka Ilaaka / Delivering to:",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentUser?.villageAddress ?: "Durgapur Village",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Logout / Profile block representing user avatar/profile as person
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                            .clickable { viewModel.logout() }
                            .testTag("logout_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "Logout",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Voice Search & Search Bar Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Samaan dhoondhein / Search...", fontSize = 13.sp, color = Color.Gray) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { viewModel.setSearchQuery("") },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = Color.Gray)
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                // Voice Search simulated inside text field for sleek density
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isVoiceSearching) WarningRed else PrimaryGreen.copy(alpha = 0.1f))
                                        .clickable { viewModel.simulateVoiceSearch() }
                                        .testTag("voice_search_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isVoiceSearching) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "Voice Search",
                                            tint = if (isVoiceSearching) Color.White else PrimaryGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("product_search_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = NeutralDark,
                            unfocusedTextColor = NeutralDark
                        )
                    )
                }
            }
        },
        bottomBar = {
            if (cart.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .clickable { showCartSheet = true }
                        .testTag("sliding_cart_trigger"),
                    color = PrimaryGreen
                ) {
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${cart.sumOf { it.quantity }} items",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹${cartSubtotal} + ₹10 Delivery",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "थैला देखें / View Cart",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(NeutralLight)
        ) {
            // Category Buttons
            item {
                Text(
                    text = "श्रेणियां / Category",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                CategoryCarousel(
                    selectedCategory = selectedCategory,
                    onSelect = { viewModel.selectCategory(it) }
                )
            }

            // Localized Offer Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(DarkGreenAccent, PrimaryGreen)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.7f)
                    ) {
                        Text(
                            text = "विशेष ऑफर / SPECIAL OFFER",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "मुफ़्त डिलीवरी / FREE DELIVERY",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Rampur Bazaar se 4km tak!",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                    
                    // Decorative bolt circle
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .offset(x = 10.dp, y = 5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .align(Alignment.CenterEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // Shops Nearby
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "आसपास की दुकानें / Featured Shops (4km Radius)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeutralDark
                    )
                    if (selectedMerchant != null) {
                        Text(
                            text = "Clear Filter / सब दिखाएं",
                            fontSize = 12.sp,
                            color = PrimaryGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { viewModel.selectMerchant(null) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    onboardedMerchants.filter { it.approved }.forEach { shop ->
                        ShopCard(
                            merchant = shop,
                            isSelected = selectedMerchant?.id == shop.id,
                            onClick = { viewModel.selectMerchant(shop) }
                        )
                    }
                }
            }

            // Active Filters indicator
            if (selectedMerchant != null || selectedCategory != null || searchQuery.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "फिल्टर चालू है / Filters Active:",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedMerchant != null) {
                            SuggestionChip(
                                onClick = { viewModel.selectMerchant(null) },
                                label = { Text(selectedMerchant!!.name.take(12) + "...", fontSize = 10.sp) },
                                icon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(10.dp)) }
                            )
                        }
                        if (selectedCategory != null) {
                            SuggestionChip(
                                onClick = { viewModel.selectCategory(null) },
                                label = { Text(selectedCategory!!, fontSize = 10.sp) },
                                icon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(10.dp)) }
                            )
                        }
                    }
                }
            }

            // Product Grid Title
            item {
                Text(
                    text = "ताजा सामान / Fresh Products (${filteredProducts.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                )
            }

            // Products Grid
            if (filteredProducts.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "कोई सामान नहीं मिला / No Products Found",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                        Text(
                            text = "कृपया दूसरी केटेगरी या दुकान चुनें।",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                items(filteredProducts.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { product ->
                            Box(modifier = Modifier.weight(1f)) {
                                ProductItemCard(
                                    product = product,
                                    cartQty = cart.find { it.product.productId == product.productId }?.quantity ?: 0,
                                    onAdd = { viewModel.addToCart(product) },
                                    onRemove = { viewModel.removeFromCart(product) }
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            
            val activeOrder = orders.find { it.orderId == trackedOrderId }
            if (activeOrder != null) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clickable { navController.navigate("customer_tracking") }
                            .testTag("live_tracking_widget"),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(2.dp, PrimaryGreen.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(LightGreenBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalShipping,
                                    contentDescription = null,
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LIVE TRACK / लाइव ट्रैक",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray
                                )
                                Text(
                                    text = when (activeOrder.deliveryStatus) {
                                        "confirmed" -> "आर्डर स्वीकार हो गया है / Order Confirmed"
                                        "packing" -> "सामान पैक हो रहा है / Packing Order"
                                        "out_for_delivery" -> "सामान निकल गया है! / Out for Delivery!"
                                        "delivered" -> "सामान पहुंच गया! / Delivered!"
                                        else -> "स्थिति: ${activeOrder.deliveryStatus}"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeutralDark
                                )
                                Text(
                                    text = "दुकान: ${activeOrder.merchantName} (Partner: Rahul Dev)",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            Surface(
                                color = LightGreenBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "आगे बढ़ें / View",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }

    // SLIDING BOTTOM CART SHEET
    if (showCartSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "आपका थैला / Your Cart",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeutralDark
                    )
                    TextButton(onClick = { viewModel.clearCart() }) {
                        Text("खाली करें / Clear All", color = WarningRed, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Restrict message if Store > 4km
                if (!isCheckoutAllowed) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarningRed.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .border(1.dp, WarningRed, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = WarningRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Bahut door hai / डिलीवरी संभव नहीं!",
                                    fontSize = 13.sp,
                                    color = WarningRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Selected shop is ${selectedMerchant?.distanceKm ?: 0.0}km away. Limit is 4km.",
                                    fontSize = 11.sp,
                                    color = NeutralDark
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Cart List items
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    items(cart) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralDark)
                                Text(item.product.regionalName, fontSize = 12.sp, color = Color.Gray)
                                Text("₹${item.product.price} / unit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.removeFromCart(item.product) },
                                    modifier = Modifier.size(28.dp).background(LightGreenBg, CircleShape)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Remove", tint = PrimaryGreen, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "${item.quantity}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = NeutralDark
                                )
                                IconButton(
                                    onClick = { viewModel.addToCart(item.product) },
                                    modifier = Modifier.size(28.dp).background(PrimaryGreen, CircleShape)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Price Summary
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NeutralLight),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("सामान का मूल्य / Subtotal", fontSize = 13.sp, color = Color.Gray)
                            Text("₹${cartSubtotal}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("डिलीवरी पार्टनर शुल्क / Partner Fee", fontSize = 13.sp, color = Color.Gray)
                            Text("₹${deliveryFee}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("कुल भुगतान / Total Amount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NeutralDark)
                            Text("₹${cartTotal}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = DarkGreenAccent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Payment Method Selector
                Text(
                    text = "भुगतान का तरीका / Select Payment Mode:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selectedPaymentMethod == "COD") LightGreenBg else NeutralLight, RoundedCornerShape(8.dp))
                            .border(1.dp, if (selectedPaymentMethod == "COD") PrimaryGreen else Color.LightGray, RoundedCornerShape(8.dp))
                            .clickable { selectedPaymentMethod = "COD" }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedPaymentMethod == "COD", onClick = { selectedPaymentMethod = "COD" })
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("COD (कैश ऑन डिलीवरी)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selectedPaymentMethod == "UPI") LightGreenBg else NeutralLight, RoundedCornerShape(8.dp))
                            .border(1.dp, if (selectedPaymentMethod == "UPI") PrimaryGreen else Color.LightGray, RoundedCornerShape(8.dp))
                            .clickable { selectedPaymentMethod = "UPI" }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedPaymentMethod == "UPI", onClick = { selectedPaymentMethod = "UPI" })
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("UPI / Razorpay", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Order Checkout Trigger Button
                Button(
                    onClick = {
                        viewModel.startCheckout(selectedPaymentMethod)
                    },
                    enabled = isCheckoutAllowed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("checkout_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("ऑर्डर करें / Place Order (₹${cartTotal})", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // REALISTIC RAZORPAY PAYMENT GATEWAY UI OVERLAY
    if (paymentState != PaymentState.Idle) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Header mimicking Razorpay Checkout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeutralDark)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("₹", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = NeutralDark)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Turant Hyperlocal", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                            Text("Order Payment", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        }
                        Text("₹${cartTotal}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    
                    // Gateway Content Area
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (paymentState) {
                            PaymentState.Processing -> {
                                Box(
                                    modifier = Modifier.size(80.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = NeutralDark,
                                        modifier = Modifier.size(60.dp),
                                        strokeWidth = 4.dp
                                    )
                                    Icon(Icons.Default.Security, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Processing Payment...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = NeutralDark
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Please do not press back or close this screen.",
                                    color = Color.Gray,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Secured by Razorpay", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            PaymentState.Success -> {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E).copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF22C55E), modifier = Modifier.size(60.dp))
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Payment Successful!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = Color(0xFF22C55E)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Your order is confirmed with the local shop.",
                                    color = Color.Gray,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(32.dp))
                                Button(
                                    onClick = {
                                        viewModel.resetPaymentState()
                                        showCartSheet = false
                                        navController.navigate("customer_tracking")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeutralDark),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Proceed to Tracking", color = Color.White)
                                }
                            }
                            is PaymentState.Failure -> {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(WarningRed.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Error, contentDescription = null, tint = WarningRed, modifier = Modifier.size(60.dp))
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Payment Failed",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = WarningRed
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    (paymentState as PaymentState.Failure).message,
                                    color = Color.Gray,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(32.dp))
                                Button(
                                    onClick = {
                                        viewModel.resetPaymentState()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeutralDark),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Retry Payment", color = Color.White)
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// CUSTOMER COMPONENTS
// ----------------------------------------------------
@Composable
fun CategoryCarousel(
    selectedCategory: String?,
    onSelect: (String?) -> Unit
) {
    // Each category mapped to (key, label, icon, unselectedBg, accentColor)
    val items = listOf(
        Quintuple("Ration", "Ration / राशन", Icons.Default.Inventory, Color(0xFFFFF7ED), Color(0xFFEA580C)),
        Quintuple("Dawa", "Dawa / दवा", Icons.Default.MedicalServices, Color(0xFFFEF2F2), Color(0xFFDC2626)),
        Quintuple("Doodh-Subzi", "Doodh / दूध-सब्ज़ी", Icons.Default.LocalFlorist, Color(0xFFF0FDF4), Color(0xFF16A34A)),
        Quintuple("Ghar ka Samaan", "Samaan / घरेलू सामान", Icons.Default.ShoppingBag, Color(0xFFEFF6FF), Color(0xFF2563EB))
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            val isSelected = selectedCategory == item.key
            Card(
                modifier = Modifier
                    .width(145.dp)
                    .clickable {
                        if (isSelected) onSelect(null) else onSelect(item.key)
                    }
                    .testTag("category_chip_${item.key}"),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) item.accentColor else item.unselectedBg
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (isSelected) item.accentColor else item.accentColor.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else item.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else NeutralDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// Helper class for Quintuple mapping
private data class Quintuple<A, B, C, D, E>(
    val key: A,
    val label: B,
    val icon: C,
    val unselectedBg: D,
    val accentColor: E
)

@Composable
fun ShopCard(
    merchant: Merchant,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isFar = merchant.distanceKm > 4.0
    
    Card(
        modifier = Modifier
            .width(185.dp)
            .clickable(onClick = onClick)
            .testTag("shop_card_${merchant.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) LightGreenBg else Color.White
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) PrimaryGreen else if (isFar) WarningRed.copy(alpha = 0.5f) else CardBorder
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isFar) WarningRed else PrimaryGreen,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "${merchant.distanceKm} km",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = GoldYellow, modifier = Modifier.size(12.dp))
                    Text(merchant.rating.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = merchant.name,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = NeutralDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "Owner: ${merchant.ownerName}",
                fontSize = 10.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = merchant.village,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = DarkGreenAccent
            )
            
            if (isFar) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "No delivery (>4km)",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarningRed
                )
            }
        }
    }
}

@Composable
fun ProductItemCard(
    product: Product,
    cartQty: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    val isOutOfStock = product.status == "out_of_stock"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(12.dp))
            .testTag("product_card_${product.productId}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Category tag
            Surface(
                color = LightGreenBg,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = product.category,
                    color = DarkGreenAccent,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Custom Vector Graphics placeholder matching category
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF0F4F0)),
                contentAlignment = Alignment.Center
            ) {
                val vectorIcon = when (product.category) {
                    "Ration" -> Icons.Default.Inventory
                    "Dawa" -> Icons.Default.MedicalServices
                    "Doodh-Subzi" -> Icons.Default.LocalFlorist
                    else -> Icons.Default.ShoppingBag
                }
                Icon(
                    imageVector = vectorIcon,
                    contentDescription = null,
                    tint = PrimaryGreen.copy(alpha = 0.6f),
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = NeutralDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = product.regionalName,
                fontSize = 11.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₹${product.price}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = NeutralDark
                )

                if (isOutOfStock) {
                    Surface(
                        color = WarningRed.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "खत्म / Out of Stock",
                            color = WarningRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                } else if (cartQty > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("qty_counter_${product.productId}")
                    ) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(24.dp).background(LightGreenBg, CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = PrimaryGreen, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = "$cartQty",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        IconButton(
                            onClick = onAdd,
                            modifier = Modifier.size(24.dp).background(PrimaryGreen, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("add_to_cart_btn_${product.productId}"),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Text("जोड़ें / Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ----------------------------------------------------
// C. LIVE ORDER TRACKING SCREEN WITH CANVAS MAP
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerTrackingScreen(
    viewModel: TurantViewModel,
    navController: NavController
) {
    val orders by viewModel.orders.collectAsState()
    val trackedOrderId by viewModel.trackedOrderId.collectAsState()
    
    val activeOrder = orders.find { it.orderId == trackedOrderId }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("लाइव ट्रैकिंग / Live Tracker", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigate("customer_home") }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        if (activeOrder == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("कोई सक्रिय आर्डर नहीं है / No active order being tracked.")
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { navController.navigate("customer_home") }) {
                    Text("वापस जाएं / Go Back")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .background(NeutralLight)
                    .padding(16.dp)
            ) {
                // Tracking Status Cards
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "ऑर्डर आईडी: ${activeOrder.orderId}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeutralDark
                                )
                                Text(
                                    text = "From: ${activeOrder.merchantName}",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                            Surface(
                                color = LightGreenBg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "₹${activeOrder.totalAmount}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkGreenAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        // Step tracker items
                        val statuses = listOf(
                            Triple("confirmed", "ऑर्डर स्वीकार किया गया / Order Confirmed", "दुकान ने आपका आर्डर स्वीकार कर लिया है।"),
                            Triple("packing", "सामान पैक हो रहा है / Packed by Shop", "दुकानदार सामान थैले में पैक कर रहा है।"),
                            Triple("out_for_delivery", "रास्ते में है / Out for Delivery (Within 4km)", "डिलीवरी साथी आपके घर की ओर आ रहा है।"),
                            Triple("delivered", "सफल डिलीवरी / Delivered Successfully", "सामान आपको सुरक्षित मिल चुका है।")
                        )

                        // Map active status to steps
                        val currentStatus = activeOrder.deliveryStatus
                        val activeStepIndex = when (currentStatus) {
                            "confirmed" -> 0
                            "packing" -> 1
                            "out_for_delivery" -> 2
                            "delivered" -> 3
                            else -> 0
                        }

                        statuses.forEachIndexed { idx, (statusKey, label, desc) ->
                            val done = idx <= activeStepIndex
                            val current = idx == activeStepIndex

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (done) PrimaryGreen else Color.LightGray),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (done) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        } else {
                                            Text("${idx + 1}", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (idx < 3) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(30.dp)
                                                .background(if (idx < activeStepIndex) PrimaryGreen else Color.LightGray)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = if (current) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (current) DarkGreenAccent else if (done) NeutralDark else Color.Gray
                                    )
                                    Text(
                                        text = desc,
                                        fontSize = 11.sp,
                                        color = if (current) NeutralDark else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // INTERACTIVE CANVAS ROADMAP
                Text(
                    text = "डिलीवरी रूट मैप / Delivery Route Map",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark
                )
                Spacer(modifier = Modifier.height(6.dp))

                val currentStatus = activeOrder.deliveryStatus
                val activeStepIndex = when (currentStatus) {
                    "confirmed" -> 0
                    "packing" -> 1
                    "out_for_delivery" -> 2
                    "delivered" -> 3
                    else -> 0
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            // Draw river or green fields background representation
                            drawRect(color = Color(0xFFF3FBF3))

                            // Roadmap path (Durgapur Village street)
                            val roadPath = Path().apply {
                                moveTo(w * 0.15f, h * 0.5f)
                                cubicTo(
                                    w * 0.40f, h * 0.2f,
                                    w * 0.60f, h * 0.8f,
                                    w * 0.85f, h * 0.5f
                                )
                            }
                            drawPath(
                                path = roadPath,
                                color = Color(0xFFE2E4E2),
                                style = Stroke(width = 24f)
                            )
                            drawPath(
                                path = roadPath,
                                color = Color.White,
                                style = Stroke(width = 2f) // Center dashed line
                            )

                            // Shop node
                            drawCircle(color = PrimaryGreen, radius = 14f, center = Offset(w * 0.15f, h * 0.5f))
                            
                            // Customer destination node
                            drawCircle(color = WarningRed, radius = 14f, center = Offset(w * 0.85f, h * 0.5f))

                            // Calculate dynamic position of delivery companion
                            val compPosition = when (activeStepIndex) {
                                0 -> Offset(w * 0.15f, h * 0.5f) // Confirmed (at shop)
                                1 -> Offset(w * 0.30f, h * 0.36f) // Packing (packing at shop)
                                2 -> Offset(w * 0.55f, h * 0.62f) // Out for delivery (midroad)
                                3 -> Offset(w * 0.85f, h * 0.5f) // Delivered (at home)
                                else -> Offset(w * 0.15f, h * 0.5f)
                            }

                            // Pulsing halo for companion
                            drawCircle(
                                color = SecondaryGreen.copy(alpha = 0.3f),
                                radius = 28f,
                                center = compPosition
                            )
                            drawCircle(
                                color = SecondaryGreen,
                                radius = 10f,
                                center = compPosition
                            )
                        }

                        // Labels floating on Canvas
                        Text(
                            text = "दुकान / Shop",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen,
                            modifier = Modifier.padding(start = 12.dp, top = 105.dp)
                        )

                        Text(
                            text = "आपका घर / Home",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarningRed,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = 105.dp)
                        )

                        // Floating Scooter Icon at companion position
                        val currentLabel = when (activeStepIndex) {
                            0, 1 -> "🛒 Packing"
                            2 -> "🛵 Out for Delivery (1.2km)"
                            3 -> "🎉 Delivered"
                            else -> "Confirmed"
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(
                                    x = when (activeStepIndex) {
                                        0 -> (-110).dp
                                        1 -> (-60).dp
                                        2 -> 20.dp
                                        3 -> 110.dp
                                        else -> (-110).dp
                                    },
                                    y = when (activeStepIndex) {
                                        0, 3 -> 0.dp
                                        1 -> (-25).dp
                                        2 -> 20.dp
                                        else -> 0.dp
                                    }
                                )
                                .background(DarkGreenAccent, RoundedCornerShape(12.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(currentLabel, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // MANUAL ACTION TEST PANEL FOR USERS (MANDATORY IN COMPREHENSIVE PROTOTYPE)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = LightGreenBg),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Interactive Test Console (आर्डर सिमुलेटर)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkGreenAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Simulate delivery updates locally. In production, this progress is pushed automatically by Dukandar or Delivery Partner.",
                            fontSize = 11.sp,
                            color = NeutralDark,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.advanceDeliveryStatus(activeOrder.orderId) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                            enabled = activeOrder.deliveryStatus != "delivered",
                            modifier = Modifier.testTag("simulate_tracking_step_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (activeOrder.deliveryStatus == "delivered") "Delivery Completed" else "Next Step / स्थिति आगे बढ़ाएं",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}


// ----------------------------------------------------
// D. MERCHANT/SHOP OWNER DASHBOARD SCREEN
// ----------------------------------------------------
@Composable
fun MerchantDashboardScreen(viewModel: TurantViewModel) {
    val orders by viewModel.orders.collectAsState()
    val products by viewModel.products.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val soundAlertTrigger by viewModel.soundAlertTrigger.collectAsState()

    var activeTab by remember { mutableStateOf("orders") } // "orders" or "inventory"

    val merchantId = "merch_verma" // Predefined Demo Merchant
    val merchantOrders = orders.filter { it.merchantId == merchantId }
    val merchantProducts = products.filter { it.merchantId == merchantId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralLight)
    ) {
        // Merchant Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(PrimaryGreen, DarkGreenAccent)
                    )
                )
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "वर्मा किराना स्टोर / Verma Kirana",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = SecondaryGreen, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Durgapur Village Hub | Online",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // MERCHANT NEW ORDER EMERGENCY SOUND CHIME NOTIFICATION
        AnimatedVisibility(
            visible = soundAlertTrigger,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .border(2.dp, WarningRed, RoundedCornerShape(12.dp))
                    .shadow(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFDF2F2))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Alert",
                        tint = WarningRed,
                        modifier = Modifier.size(36.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "नया आर्डर आया है! / New Order Received!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarningRed
                        )
                        Text(
                            text = "Chime playing. Please review and accept order quickly.",
                            fontSize = 11.sp,
                            color = NeutralDark
                        )
                    }
                    Button(
                        onClick = { viewModel.dismissMerchantNotification() },
                        colors = ButtonDefaults.buttonColors(containerColor = WarningRed)
                    ) {
                        Text("सत्यापित करें / OK", fontSize = 11.sp)
                    }
                }
            }
        }

        // Tabs Toggle selector
        TabRow(
            selectedTabIndex = if (activeTab == "orders") 0 else 1,
            containerColor = Color.White,
            contentColor = PrimaryGreen,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[if (activeTab == "orders") 0 else 1]),
                    color = PrimaryGreen
                )
            }
        ) {
            Tab(
                selected = activeTab == "orders",
                onClick = { activeTab = "orders" },
                text = { Text("आर्डर कतार / Orders (${merchantOrders.size})", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeTab == "inventory",
                onClick = { activeTab = "inventory" },
                text = { Text("दुकान का सामान / Inventory", fontWeight = FontWeight.Bold) }
            )
        }

        // Content Display
        Box(modifier = Modifier.weight(1f)) {
            if (activeTab == "orders") {
                // Incoming Orders Queue Panel
                if (merchantOrders.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(40.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AssignmentLate, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("कोई नया आर्डर नहीं है / No orders yet.", fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("ग्राहक आर्डर करेंगे तो यहाँ दिखेगा।", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(merchantOrders) { order ->
                            MerchantOrderCard(
                                order = order,
                                onAccept = { viewModel.updateMerchantOrderStatus(order.orderId, "packing") },
                                onPacked = { viewModel.updateMerchantOrderStatus(order.orderId, "out_for_delivery") },
                                onDelivered = { viewModel.updateMerchantOrderStatus(order.orderId, "delivered") }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                    }
                }
            } else {
                // Merchant Inventory Control Panel List
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(merchantProducts) { product ->
                        MerchantInventoryCard(
                            product = product,
                            onUpdate = { price, inStock ->
                                viewModel.updateProductStock(product.productId, price, inStock)
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(100.dp)) }
                }
            }
        }
    }
}

// ----------------------------------------------------
// MERCHANT COMPONENTS
// ----------------------------------------------------
@Composable
fun MerchantOrderCard(
    order: Order,
    onAccept: () -> Unit,
    onPacked: () -> Unit,
    onDelivered: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("merchant_order_${order.orderId}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ID: ${order.orderId}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeutralDark
                    )
                    val dateStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(order.timestamp))
                    Text(
                        text = "Time: $dateStr",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                Surface(
                    color = when (order.deliveryStatus) {
                        "confirmed" -> WarningRed.copy(alpha = 0.1f)
                        "packing" -> GoldYellow.copy(alpha = 0.1f)
                        else -> LightGreenBg
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = order.deliveryStatus.uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        color = when (order.deliveryStatus) {
                            "confirmed" -> WarningRed
                            "packing" -> Color(0xFFD4AC0D)
                            else -> DarkGreenAccent
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Order items sub-list
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NeutralLight)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    order.items.forEach { cartItem ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${cartItem.product.name} x ${cartItem.quantity}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = NeutralDark
                            )
                            Text(
                                text = "₹${cartItem.product.price * cartItem.quantity}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeutralDark
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("कुल मूल्य / Total:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeutralDark)
                        Text("₹${order.totalAmount}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = PrimaryGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Step Progress Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (order.deliveryStatus) {
                    "confirmed" -> {
                        Button(
                            onClick = onAccept,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                            modifier = Modifier.testTag("accept_order_${order.orderId}")
                        ) {
                            Text("आर्डर स्वीकार करें / Accept", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    "packing" -> {
                        Button(
                            onClick = onPacked,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldYellow),
                            modifier = Modifier.testTag("pack_order_${order.orderId}")
                        ) {
                            Text("सामान पैक हो गया / Packed", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                    "out_for_delivery" -> {
                        Button(
                            onClick = onDelivered,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                            modifier = Modifier.testTag("deliver_order_${order.orderId}")
                        ) {
                            Text("डिलिवर हुआ / Mark Delivered", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Text(
                            text = "✅ Delivered Successfully",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MerchantInventoryCard(
    product: Product,
    onUpdate: (Double, Boolean) -> Unit
) {
    var priceText by remember { mutableStateOf(product.price.toString()) }
    var inStock by remember { mutableStateOf(product.status == "in_stock") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("merchant_inv_${product.productId}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1.3f)) {
                Text(product.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeutralDark)
                Text(product.regionalName, fontSize = 12.sp, color = Color.Gray)
                Text("Category: ${product.category}", fontSize = 10.sp, color = Color.Gray)
            }

            // Editable Price Field
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("मूल्य / Price", fontSize = 10.sp, color = Color.Gray)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val curr = priceText.toDoubleOrNull() ?: 0.0
                            if (curr > 5.0) {
                                val next = curr - 5.0
                                priceText = next.toString()
                                onUpdate(next, inStock)
                            }
                        },
                        modifier = Modifier.size(24.dp).background(LightGreenBg, CircleShape)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(12.dp))
                    }
                    
                    Text("₹$priceText", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeutralDark)

                    IconButton(
                        onClick = {
                            val curr = priceText.toDoubleOrNull() ?: 0.0
                            val next = curr + 5.0
                            priceText = next.toString()
                            onUpdate(next, inStock)
                        },
                        modifier = Modifier.size(24.dp).background(PrimaryGreen, CircleShape)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Toggle switch for Stock
            Column(
                modifier = Modifier.weight(0.9f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (inStock) "स्टॉक में है" else "ख़त्म", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (inStock) PrimaryGreen else WarningRed)
                Switch(
                    checked = inStock,
                    onCheckedChange = {
                        inStock = it
                        val priceVal = priceText.toDoubleOrNull() ?: product.price
                        onUpdate(priceVal, it)
                    },
                    modifier = Modifier.testTag("stock_switch_${product.productId}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PrimaryGreen
                    )
                )
            }
        }
    }
}


// ----------------------------------------------------
// E. CENTRAL ADMIN PANEL SCREEN
// ----------------------------------------------------
@Composable
fun AdminPanelScreen(viewModel: TurantViewModel) {
    val stats by viewModel.adminMetrics.collectAsState()
    val onboardedMerchants by viewModel.onboardedMerchants.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralLight)
    ) {
        // Admin Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(NeutralDark, Color(0xFF1A252F))
                    )
                )
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "केंद्रीय प्रबंधक / Central Admin Panel",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Rural Regional Operations Control Room",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                IconButton(onClick = { viewModel.logout() }) {
                    Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // METRICS GRID TITLE
            item {
                Text(
                    text = "ग्रामीण वाणिज्यिक विवरण / Operation Performance Metrics",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark
                )
            }

            // Stat Cards Grid
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatCard(
                            title = "सक्रिय गांव / Active Villages",
                            value = "${stats.totalVillages} Villages",
                            icon = Icons.Default.LocationCity,
                            color = PrimaryGreen,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            title = "कुल राजस्व / Total Revenue",
                            value = "₹${stats.totalRevenue}",
                            icon = Icons.Default.AccountBalanceWallet,
                            color = SecondaryGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatCard(
                            title = "सक्रिय आर्डर / Active Deliveries",
                            value = "${stats.activeDeliveries} Active",
                            icon = Icons.Default.LocalShipping,
                            color = GoldYellow,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            title = "लंबित स्वीकृतियां / Shop approvals",
                            value = "${stats.pendingApprovals} Pending",
                            icon = Icons.Default.CheckCircle,
                            color = WarningRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // SHOP ONBOARDING CONTROL SECTION
            item {
                Text(
                    text = "नई दुकानों की स्वीकृति / Shopkeeper Onboarding Approval Request Queue",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark
                )
            }

            val pendingMerchants = onboardedMerchants.filter { !it.approved }
            if (pendingMerchants.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "सभी दुकानें स्वीकृत हैं / All shopkeeper approvals up to date.",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(pendingMerchants) { merch ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_approval_${merch.id}"),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, WarningRed.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = merch.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeutralDark
                                    )
                                    Text(
                                        text = "Onboarder: ${merch.ownerName}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }

                                Surface(
                                    color = WarningRed.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "Awaiting Verification",
                                        color = WarningRed,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Location: ${merch.village} (Distance calculated: ${merch.distanceKm}km)",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { viewModel.approveShop(merch.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                    modifier = Modifier.testTag("approve_btn_${merch.id}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("स्वीकृत करें / Approve Shop", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }
}

@Composable
fun AdminStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.shadow(2.dp, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(color.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = NeutralDark)
            Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
        }
    }
}
