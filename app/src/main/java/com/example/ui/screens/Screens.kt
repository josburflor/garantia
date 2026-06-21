package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.data.model.Product
import com.example.data.model.Repair
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

// Helper formatting functions
fun formatPrice(value: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale("es", "ES"))
    return format.format(value)
}

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
    return sdf.format(Date(timestamp))
}

@Composable
fun AppNavigation(viewModel: AppViewModel, navController: NavController, currentRoute: String) {
    val userSession by viewModel.currentUser.collectAsStateWithLifecycle()

    // Dynamic redirection on login/logout state change, preventing duplicate navigation loops
    LaunchedEffect(userSession) {
        val currentDest = navController.currentBackStackEntry?.destination?.route
        if (userSession == null) {
            if (currentDest != null && currentDest != "welcome" && currentDest != "register") {
                navController.navigate("welcome") {
                    popUpTo(0) { inclusive = true }
                }
            }
        } else {
            // If logged in, redirect to dashboard if they are on onboarding screens
            if (currentDest == null || currentDest == "welcome" || currentDest == "register") {
                navController.navigate("dashboard") {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController as NavHostController,
        startDestination = "welcome",
        modifier = Modifier.fillMaxSize()
    ) {
        composable("welcome") {
            WelcomeScreen(
                onStart = { navController.navigate("register") },
                onLogin = { viewModel.login("demo@garantiadigital.es", "Javier Modesto") }
            )
        }
        composable("register") {
            RegisterScreen(
                onRegister = { name, email -> viewModel.signUp(name, email) },
                onBack = { navController.navigate("welcome") }
            )
        }
        composable("dashboard") {
            MainScaffold(viewModel, navController, "dashboard") {
                DashboardScreen(viewModel = viewModel, navController = navController)
            }
        }
        composable("calendar") {
            MainScaffold(viewModel, navController, "calendar") {
                CalendarScreen(viewModel = viewModel, navController = navController)
            }
        }
        composable("assistant") {
            MainScaffold(viewModel, navController, "assistant") {
                AssistantScreen(viewModel = viewModel, navController = navController)
            }
        }
        composable("paywall") {
            PaywallScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable("scan") {
            ScanScreen(viewModel = viewModel, onDone = { navController.navigate("dashboard") })
        }
        composable("product_detail") {
            ProductDetailScreen(viewModel = viewModel, navController = navController)
        }
        composable("claim") {
            ClaimScreen(viewModel = viewModel, onDone = { navController.navigate("dashboard") })
        }
    }
}

@Composable
fun MainScaffold(
    viewModel: AppViewModel,
    navController: NavController,
    currentRoute: String,
    content: @Composable () -> Unit
) {
    Scaffold(
        bottomBar = {
            BottomNavBar(
                currentRoute = currentRoute,
                onNavigate = { route ->
                    if (route != currentRoute) {
                        navController.navigate(route) {
                            popUpTo("dashboard") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            content()
        }
    }
}

// Beautiful animated Stitch Mascot drawn purely in Jetpack Compose Vector Canvas
@Composable
fun StitchMascotAnimated(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "stitch")
    
    // Smooth ear swinging animation
    val earSwing by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ear"
    )
    
    // Cute automatic eye blinking cycle
    val eyeBlink by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3500
                1f at 0
                1f at 3300
                0.05f at 3400
                1f at 3500
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )

    Box(
        modifier = modifier
            .size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f + 12.dp.toPx())
            val headRadius = 66.dp.toPx()

            // Draw Ears behind head (Large, expressive ears)
            // Left Ear
            rotate(degrees = -25f + earSwing, pivot = Offset(center.x - 40.dp.toPx(), center.y - 15.dp.toPx())) {
                drawOval(
                    color = Color(0xFF066CB4), // Stitch deep body blue
                    topLeft = Offset(center.x - 130.dp.toPx(), center.y - 125.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(95.dp.toPx(), 50.dp.toPx())
                )
                drawOval(
                    color = Color(0xFFF7A6C3), // Stitch inner pink ear
                    topLeft = Offset(center.x - 110.dp.toPx(), center.y - 115.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(65.dp.toPx(), 30.dp.toPx())
                )
            }

            // Right Ear
            rotate(degrees = 25f - earSwing, pivot = Offset(center.x + 40.dp.toPx(), center.y - 15.dp.toPx())) {
                drawOval(
                    color = Color(0xFF066CB4),
                    topLeft = Offset(center.x + 35.dp.toPx(), center.y - 125.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(95.dp.toPx(), 50.dp.toPx())
                )
                drawOval(
                    color = Color(0xFFF7A6C3),
                    topLeft = Offset(center.x + 45.dp.toPx(), center.y - 115.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(65.dp.toPx(), 30.dp.toPx())
                )
            }

            // Draw Stitch central Head
            drawOval(
                color = Color(0xFF066CB4),
                topLeft = Offset(center.x - headRadius, center.y - 56.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(headRadius * 2, 112.dp.toPx())
            )

            // Draw cute lighter space eye-mask spots (characteristic face details)
            drawOval(
                color = Color(0xFF9FD3FC), // light belly blue
                topLeft = Offset(center.x - 52.dp.toPx(), center.y - 34.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(46.dp.toPx(), 56.dp.toPx())
            )
            drawOval(
                color = Color(0xFF9FD3FC),
                topLeft = Offset(center.x + 6.dp.toPx(), center.y - 34.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(46.dp.toPx(), 56.dp.toPx())
            )

            // Draw big expressive eyes
            drawOval(
                color = Color(0xFF071F3B), // Deep dark Navy eye body
                topLeft = Offset(center.x - 46.dp.toPx(), center.y - (22.dp.toPx() * eyeBlink)),
                size = androidx.compose.ui.geometry.Size(32.dp.toPx(), 38.dp.toPx() * eyeBlink)
            )
            drawOval(
                color = Color(0xFF071F3B),
                topLeft = Offset(center.x + 14.dp.toPx(), center.y - (22.dp.toPx() * eyeBlink)),
                size = androidx.compose.ui.geometry.Size(32.dp.toPx(), 38.dp.toPx() * eyeBlink)
            )

            // Shiny eye sparkles
            if (eyeBlink > 0.4f) {
                drawCircle(
                    color = Color.White,
                    radius = 4.5f.dp.toPx(),
                    center = Offset(center.x - 38.dp.toPx(), center.y - 14.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.5f.dp.toPx(),
                    center = Offset(center.x + 22.dp.toPx(), center.y - 14.dp.toPx())
                )
            }

            // Draw large rounded deep blue nose
            drawOval(
                color = Color(0xFF0C1E36),
                topLeft = Offset(center.x - 16.dp.toPx(), center.y - 10.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(32.dp.toPx(), 22.dp.toPx())
            )

            // Whimsical wide mouth smile arc
            drawArc(
                color = Color(0xFF071F3B),
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(center.x - 28.dp.toPx(), center.y + 10.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(56.dp.toPx(), 22.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f.dp.toPx())
            )
        }
    }
}

// 1. Onboarding/Landing Screen with Aloha Hawaiian Stitch aesthetics
@Composable
fun WelcomeScreen(onStart: () -> Unit, onLogin: () -> Unit) {
    val transitionState = remember { MutableTransitionState(false) }.apply { targetState = true }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        BackgroundPink, // Soft light blue-pink
                        Color.White
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // Stitch Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "🌀", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ohana Garantía",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TechIndigo,
                    letterSpacing = (-1).sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "🌺", fontSize = 28.sp)
            }
    
            Spacer(modifier = Modifier.height(12.dp))
    
            // Beautiful interactive animated mascot
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(
                                MutedIndigo.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                StitchMascotAnimated()
            }
    
            Spacer(modifier = Modifier.height(16.dp))
    
            // Titles with full Lilo & Stitch references
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "¡Aloha! Ohana significa\nprotección permanente 🌊",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepBlue,
                    textAlign = TextAlign.Center,
                    lineHeight = 31.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "\"Ohana significa familia, y familia significa que tus facturas y garantías nunca se quedan atrás ni se olvidan.\"",
                    fontSize = 14.sp,
                    color = OutlineGrey,
                    style = androidx.compose.ui.text.TextStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
    
            Spacer(modifier = Modifier.height(28.dp))
    
            // Action Buttons
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(6.dp, RoundedCornerShape(50))
                        .testTag("comenzar_gratis_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = TechIndigo)
                ) {
                    Text(text = "Crear Mi Espacio 🌺", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
    
                Button(
                    onClick = onLogin,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("iniciar_sesion_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceLowest),
                    border = BorderStroke(1.5.dp, TechIndigo.copy(alpha = 0.7f))
                ) {
                    Text(text = "Entrar como Javier Modesto 🌀", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TechIndigo)
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// 2. Account Registration Screen
@Composable
fun RegisterScreen(onRegister: (String, String) -> Unit, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Header navigation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Garantía Digital",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepBlue
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .background(SurfaceLow, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Volver", modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Text Titles
            Text("Crear cuenta", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Únete a la nueva era de protección y garantías inteligentes.", fontSize = 15.sp, color = OutlineGrey)

            Spacer(modifier = Modifier.height(32.dp))

            // Social Register Cards
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { onRegister("Google User", "google_user@gmail.com") },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, OutlineGrey.copy(alpha = 0.3f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = TechIndigo)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Continuar con Google", color = OnSurfaceText, fontWeight = FontWeight.Medium)
                    }
                }

                Button(
                    onClick = { onRegister("Apple User", "apple_user@icloud.com") },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBlue)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Continuar con Apple", color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Divider
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f).height(1.dp).background(OutlineGrey.copy(alpha = 0.2f)))
                Text("O regístrate con email", fontSize = 12.sp, color = OutlineGrey, modifier = Modifier.padding(horizontal = 16.dp))
                Box(modifier = Modifier.weight(1f).height(1.dp).background(OutlineGrey.copy(alpha = 0.2f)))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Form Fields
            Text("Nombre completo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OnSurfaceText, modifier = Modifier.padding(start = 16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            TextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("John Doe") },
                modifier = Modifier.fillMaxWidth().testTag("username_input"),
                shape = RoundedCornerShape(50),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SurfaceLow,
                    unfocusedContainerColor = SurfaceLow,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Email y contraseña", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OnSurfaceText, modifier = Modifier.padding(start = 16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            TextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text("email@ejemplo.com") },
                modifier = Modifier.fillMaxWidth().testTag("email_input"),
                shape = RoundedCornerShape(50),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SurfaceLow,
                    unfocusedContainerColor = SurfaceLow,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Tu contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().testTag("password_input"),
                shape = RoundedCornerShape(50),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SurfaceLow,
                    unfocusedContainerColor = SurfaceLow,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Create Button
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (name.isNotEmpty() && email.isNotEmpty()) {
                        onRegister(name, email)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("submit_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TechIndigo)
            ) {
                Text("Crear mi cuenta", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Lock, contentDescription = "Security", tint = OutlineGrey, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ENCRIPTACIÓN AES-256", fontSize = 10.sp, color = OutlineGrey, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 3. Main Dashboard Screen (Inicio)
@Composable
fun DashboardScreen(viewModel: AppViewModel, navController: NavController) {
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val userSession by viewModel.currentUser.collectAsStateWithLifecycle()

    var showQuickAddForm by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                // Profile header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SurfaceContainer)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = DeepBlue, modifier = Modifier.fillMaxSize().padding(4.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = userSession?.name ?: "Usuario", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            Text(text = if (isPremium) "Plan Premium" else "Plan Gratuito", fontSize = 12.sp, color = TechIndigo)
                        }
                    }
                    
                    // Header crown/premium banner link
                    IconButton(
                        onClick = { navController.navigate("paywall") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star, 
                            contentDescription = "Premium Mode", 
                            tint = if (isPremium) AccentGold else OutlineGrey,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Stats grid (Bento style)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card 1: Garantías Activas
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(128.dp)
                                .shadow(4.dp, RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = TechIndigo, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Activas", fontSize = 12.sp, color = OutlineGrey)
                                }
                                Text("${stats.activeWarranties}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            }
                        }

                        // Card 2: Próximas a vencer
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(128.dp)
                                .shadow(4.dp, RoundedCornerShape(16.dp))
                                .background(RedAlertContainer.copy(alpha = 0.5f))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = RedAlert, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Por vencer", fontSize = 12.sp, color = RedAlert)
                                }
                                Text("${stats.soonToExpire}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = RedAlert)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card 3: Valor protegido
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(128.dp)
                                .shadow(4.dp, RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = TechIndigo, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Protegido", fontSize = 12.sp, color = OutlineGrey)
                                }
                                Text(formatPrice(stats.protectedValue), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TechIndigo)
                            }
                        }

                        // Card 4: Productos registrados
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(128.dp)
                                .shadow(4.dp, RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Inventory, contentDescription = null, tint = OutlineGrey, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Registrados", fontSize = 12.sp, color = OutlineGrey)
                                }
                                Text("${stats.registeredProducts}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            }
                        }
                    }
                }
            }

            // Banner Highlight
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = DeepBlue),
                    onClick = {
                        // Pick a soon-to-expire MacBook
                        products.firstOrNull { it.status == "Vence Pronto" }?.let {
                            viewModel.setActiveProduct(it)
                            navController.navigate("product_detail")
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Optimización de Garantía", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tu MacBook Air M2 vence pronto. Revisa los detalles de reclamación y extensión.",
                                color = AccentGold,
                                fontSize = 12.sp
                            )
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
                    }
                }
            }

            // Products header list
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Productos Recientes", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                    TextButton(onClick = { showQuickAddForm = true }) {
                        Text("Añadir Manual", color = TechIndigo, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Products lists
            val recentProducts = products.take(10)
            if (recentProducts.isEmpty()) {
                item {
                    Text("Cargando productos...", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            } else {
                items(recentProducts) { product ->
                    ProductCardItem(product = product, onClick = {
                        viewModel.setActiveProduct(product)
                        navController.navigate("product_detail")
                    })
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        // Floating pill bottom scanner add
        FloatingActionButton(
            onClick = {
                // Instantly navigate to scanner simulation
                navController.navigate("scan")
            },
            shape = CircleShape,
            containerColor = TechIndigo,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 24.dp, end = 20.dp)
                .size(64.dp)
                .testTag("add_item_fab")
        ) {
            Icon(Icons.Default.PhotoCamera, contentDescription = "Escanear ticket", modifier = Modifier.size(28.dp))
        }

        // Quick manual item register mock modal sheet dialog
        if (showQuickAddForm) {
            ManualAddDialog(
                onDismiss = { showQuickAddForm = false },
                onAdd = { name, brand, date, price, cat, years ->
                    viewModel.addManualFormProduct(name, brand, date, price, cat, years)
                    showQuickAddForm = false
                }
            )
        }
    }
}

@Composable
fun ProductCardItem(product: Product, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Placeholder/Coil Image
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceLow),
                contentAlignment = Alignment.Center
            ) {
                if (product.imageUrl != null) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when(product.category) {
                            "Móviles" -> Icons.Default.PhoneIphone
                            "Ordenadores" -> Icons.Default.LaptopMac
                            "Relojes" -> Icons.Default.Watch
                            else -> Icons.Default.Tv
                        },
                        contentDescription = null,
                        tint = TechIndigo
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = product.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = "Comprado: ${formatDate(product.purchaseDate)}", fontSize = 12.sp, color = OutlineGrey)
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                val badgeColor = if (product.status == "Vigente") TechIndigo.copy(alpha = 0.12f) else RedAlertContainer
                val badgeText = if (product.status == "Vigente") TechIndigo else RedAlert
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = product.status.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = OutlineGrey)
            }
        }
    }
}

// Dialog for manual item registration
@Composable
fun ManualAddDialog(onDismiss: () -> Unit, onAdd: (String, String, String, Double, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf("2026-06-11") }
    var priceStr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Móviles") }
    var years by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir Producto Manualmente", fontWeight = FontWeight.Bold, color = DeepBlue) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                TextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del Producto") })
                TextField(value = brand, onValueChange = { brand = it }, label = { Text("Marca / Tienda") })
                TextField(value = dateStr, onValueChange = { dateStr = it }, label = { Text("Fecha Compra (YYYY-MM-DD)") })
                TextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Importe (€)") })
                TextField(value = category, onValueChange = { category = it }, label = { Text("Categoría (e.g. Móviles, Relojes, Sonido)") })
                TextField(value = years, onValueChange = { years = it }, label = { Text("Años de Garantía") })
            }
        },
        confirmButton = {
            Button(onClick = {
                val cleanPrice = priceStr.toDoubleOrNull() ?: 0.0
                val cleanYears = years.toIntOrNull() ?: 3
                if (name.isNotEmpty() && brand.isNotEmpty()) {
                    onAdd(name, brand, dateStr, cleanPrice, category, cleanYears)
                }
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

// 4. Calendar Screen
@Composable
fun CalendarScreen(viewModel: AppViewModel, navController: NavController) {
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val monthOffset by viewModel.calendarMonthOffset.collectAsStateWithLifecycle()

    // Solve target dates
    val targetCalendar = Calendar.getInstance().apply {
        add(Calendar.MONTH, monthOffset)
    }
    val currentMonthName = targetCalendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale("es", "ES"))
        ?.replaceFirstChar { it.titlecase() } ?: "Calendario"
    val currentYear = targetCalendar.get(Calendar.YEAR)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header Months selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "$currentMonthName $currentYear", fontSize = 12.sp, color = OutlineGrey, fontWeight = FontWeight.Bold)
                Text(text = "Próximos Vencimientos", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { viewModel.changeCalendarMonth(-1) }, modifier = Modifier.background(SurfaceLow, CircleShape).size(36.dp)) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                }
                IconButton(onClick = { viewModel.changeCalendarMonth(1) }, modifier = Modifier.background(SurfaceLow, CircleShape).size(36.dp)) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                }
            }
        }

        // Premium Calendar view structure
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Calendar Weekday label rows
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("L", "M", "X", "J", "V", "S", "D").forEach { day ->
                        Text(
                            text = day,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = OutlineGrey,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Generate visual representation days grid for mockup display
                val daysRows = listOf(
                    listOf(29, 30, 1, 2, 3, 4, 5),
                    listOf(6, 7, 8, 9, 10, 11, 12),
                    listOf(13, 14, 15, 16, 17, 18, 19),
                    listOf(20, 21, 22, 23, 24, 25, 26)
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    daysRows.forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            week.forEach { dayNum ->
                                val isActiveEvent = dayNum == 12 || dayNum == 18 || dayNum == 22
                                val isToday = dayNum == 14
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(if (isToday) TechIndigo else Color.Transparent)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$dayNum",
                                            fontSize = 14.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isToday) Color.White else if (dayNum > 28 && week == daysRows.first()) OutlineGrey.copy(alpha = 0.5f) else OnSurfaceText
                                        )
                                        if (isActiveEvent && !isToday) {
                                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(TechIndigo))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Horizontal Urgent Alerts Scroll section
        Text("Alertas de Urgencia", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                Card(
                    modifier = Modifier.width(260.dp),
                    colors = CardDefaults.cardColors(containerColor = RedAlertContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = RedAlert)
                            Text("En 2 días", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RedAlert)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("MacBook Pro 14\"", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RedAlert)
                        Text("La garantía de AppleCare está por expirar.", fontSize = 12.sp, color = RedAlert.copy(alpha = 0.8f))
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.width(260.dp),
                    colors = CardDefaults.cardColors(containerColor = AccentGold.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = DeepBlue)
                            Text("En 5 días", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Cámara Sony Alpha", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                        Text("Mantenimiento preventivo recomendado.", fontSize = 12.sp, color = DeepBlue.copy(alpha = 0.8f))
                    }
                }
            }
        }

        // Agenda List
        Text("Agenda Detallada", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            item {
                AgendaItemRow(dayStr = "18", monthStr = "MAY", title = "Aspiradora Dyson V15", desc = "Fin de garantía comercial", tag = "Evento prioritario", tagColor = TechIndigo)
            }
            item {
                AgendaItemRow(dayStr = "22", monthStr = "MAY", title = "Smart TV Samsung 65\"", desc = "Revisión de seguro de hogar", tag = "Recordatorio estándar", tagColor = OutlineGrey)
            }
            item {
                AgendaItemRow(dayStr = "02", monthStr = "JUN", title = "iPhone 15 Pro", desc = "Renovación de póliza anual", tag = null, tagColor = OutlineGrey)
            }
        }
    }
}

@Composable
fun AgendaItemRow(dayStr: String, monthStr: String, title: String, desc: String, tag: String?, tagColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(48.dp)
                    .drawBehind {
                        drawLine(
                            color = SurfaceContainer,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 2f
                        )
                    }
                    .padding(end = 8.dp)
            ) {
                Text(monthStr, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OutlineGrey)
                Text(dayStr, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                Text(desc, fontSize = 12.sp, color = OutlineGrey)
                if (tag != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(tagColor))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tag, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tagColor)
                    }
                }
            }
        }
    }
}

// 5. AI Assistant Dialog Chat (Estilo Chat GPT)
@Composable
fun AssistantScreen(viewModel: AppViewModel, navController: NavController) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isTyping by viewModel.isAssistantTyping.collectAsStateWithLifecycle()
    var textInput by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Welcome and Conversation logs
        Column(modifier = Modifier.weight(1f)) {
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Asistente de Garantías", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                IconButton(onClick = { viewModel.clearChat() }) {
                    Icon(Icons.Default.Delete, contentDescription = "Borrar conversación", tint = OutlineGrey)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Static welcoming header if conversation is minimal
                if (messages.size <= 1) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(TechIndigo, MutedIndigo))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("¡Hola! Soy tu asistente.", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                        Text(
                            "Puedo ayudarte a gestionar tus compras y garantías en segundos.",
                            fontSize = 14.sp,
                            color = OutlineGrey,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }

                // Chat Messages bubbles
                messages.forEach { message ->
                    val isAssistant = message.sender == "asistente"
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(),
                        horizontalAlignment = if (isAssistant) Alignment.Start else Alignment.End
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .wrapContentWidth(align = if (isAssistant) Alignment.Start else Alignment.End)
                                .shadow(2.dp, RoundedCornerShape(16.dp))
                                .background(if (isAssistant) Color.White else DeepBlue)
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = message.text, 
                                    fontSize = 14.sp, 
                                    color = if (isAssistant) OnSurfaceText else Color.White
                                )
                                
                                // Support attaching related custom product attachment link cards directly inside chat bubble!
                                if (message.productIdLink != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = SurfaceLow),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            // Handle redirection to product detail
                                            navController.navigate("dashboard")
                                        }
                                    ) {
                                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.LaptopMac, contentDescription = null, tint = TechIndigo)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("MacBook Air M2", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                                                Text("VENCE EN 12 DÍAS", fontSize = 10.sp, color = RedAlert, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isAssistant) "Hace 1 min" else "Ahora",
                            fontSize = 10.sp,
                            color = OutlineGrey,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                // Typing Indicator
                if (isTyping) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Analizando tu solicitud", fontSize = 12.sp, color = TechIndigo)
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(TechIndigo))
                    }
                }
            }
        }

        // Suggestions Horizontal Scroll + Send prompt inputs
        Column {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val suggestions = listOf(
                    "¿Qué garantías vencen pronto?",
                    "¿Cuánto dinero tengo protegido?",
                    "Muéstrame mis compras Samsung",
                    "Encuentra la factura de mi televisión"
                )
                items(suggestions) { keyword ->
                    Button(
                        onClick = { viewModel.sendChatMessage(keyword) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SurfaceContainer),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(keyword, fontSize = 12.sp, color = OnSurfaceText, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Text input container
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, top = 8.dp)
                    .shadow(4.dp, RoundedCornerShape(50))
                    .background(Color.White)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TechIndigo)
                Spacer(modifier = Modifier.width(8.dp))
                TextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Escribe al asistente...") },
                    modifier = Modifier.weight(1f),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (textInput.isNotEmpty()) {
                            viewModel.sendChatMessage(textInput)
                            textInput = ""
                        }
                    })
                )
                IconButton(
                    onClick = {
                        if (textInput.isNotEmpty()) {
                            viewModel.sendChatMessage(textInput)
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(TechIndigo, MutedIndigo)))
                ) {
                    Icon(Icons.AutoMirrored.Default.Send, contentDescription = "Enviar", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// 6. Product Detail Screen
@Composable
fun ProductDetailScreen(viewModel: AppViewModel, navController: NavController) {
    val activeProduct by viewModel.activeProduct.collectAsStateWithLifecycle()
    val allRepairs by viewModel.allRepairs.collectAsStateWithLifecycle()

    var showAddRepairDialog by remember { mutableStateOf(false) }

    val product = activeProduct ?: return

    val itemRepairs = allRepairs.filter { it.productId == product.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))

            // Navigation status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }, modifier = Modifier.background(SurfaceLow, CircleShape).size(36.dp)) {
                    Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Volver")
                }
                Text("Detalle del Producto", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                IconButton(onClick = { /* Share stub */ }, modifier = Modifier.background(SurfaceLow, CircleShape).size(36.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Compartir")
                }
            }
        }

        // Card image header
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(SurfaceLow),
                        contentAlignment = Alignment.Center
                    ) {
                        if (product.imageUrl != null) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = OutlineGrey, modifier = Modifier.size(72.dp))
                        }

                        // Verificado Badge overlay
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.9f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = TechIndigo, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Verificado", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = product.brand.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TechIndigo)
                                Text(text = product.name, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatPrice(product.price), fontSize = 21.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                                Text("Comprado: ${formatDate(product.purchaseDate)}", fontSize = 11.sp, color = OutlineGrey)
                            }
                        }
                    }
                }
            }
        }

        // Warranty state highlighted representation
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(SecondaryFixedCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = OnSecondaryFixed, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Estado de Garantía", fontSize = 11.sp, color = OutlineGrey)
                                Text(
                                    text = product.status,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (product.status == "Vigente") TechIndigo else RedAlert
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Expira en 18 meses", fontSize = 13.sp, color = DeepBlue, fontWeight = FontWeight.Medium)
                            Text("Abril 2025", fontSize = 11.sp, color = OutlineGrey)
                        }
                    }

                    // Simulated Progress elapsed bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Inicio (Oct 2023)", fontSize = 11.sp, color = OutlineGrey)
                            Text("Fin (Oct 2025)", fontSize = 11.sp, color = OutlineGrey)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(SurfaceContainer)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(TechIndigo)
                            )
                        }
                    }
                }
            }
        }

        // Action grids: Ver factura, Reclamar garantía, Añadir reparación
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // View Invoice Button
                Button(
                    onClick = { /* PDF preview stub */ },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .shadow(2.dp, RoundedCornerShape(16.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, tint = DeepBlue)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text("Ver Factura", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            Text("PDF original de compra", fontSize = 11.sp, color = OutlineGrey)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = OutlineGrey)
                    }
                }

                // AI Claim trigger
                Button(
                    onClick = {
                        viewModel.setActiveProduct(product)
                        navController.navigate("claim")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .shadow(2.dp, RoundedCornerShape(16.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text("Reclamar Garantía con IA", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Asistencia prioritaria 24/7", fontSize = 11.sp, color = AccentGold)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
                    }
                }

                // Add Repair Trigger
                Button(
                    onClick = { showAddRepairDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .shadow(2.dp, RoundedCornerShape(16.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = DeepBlue)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text("Añadir Reparación", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            Text("Registrar historial técnico del equipo", fontSize = 11.sp, color = OutlineGrey)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = OutlineGrey)
                    }
                }
            }
        }

        // Historical Technical Repairs List section
        if (itemRepairs.isNotEmpty()) {
            item {
                Text("Historial de Reparaciones", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = OutlineGrey)
            }
            items(itemRepairs) { repairObj ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLow)
                ) {
                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(repairObj.description, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            Text(formatDate(repairObj.repairDate), fontSize = 11.sp, color = OutlineGrey)
                        }
                        Text(formatPrice(repairObj.cost), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TechIndigo)
                    }
                }
            }
        }

        // Technical Specifications disclosure block
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ESPECIFICACIONES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OutlineGrey)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SpecificationRow(label = "Número de serie", value = product.serialNumber ?: "GAR-88219-X")
                        SpecificationRow(label = "Distribuidor", value = product.seller ?: "MediaMarkt")
                        SpecificationRow(label = "Tipo de Cobertura", value = product.coverageType ?: "Full Protection Plan")
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showAddRepairDialog) {
        AddRepairDialog(
            onDismiss = { showAddRepairDialog = false },
            onAdd = { desc, cost ->
                viewModel.addProductRepair(product.id, desc, cost)
                showAddRepairDialog = false
            }
        )
    }
}

@Composable
fun SpecificationRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = OutlineGrey, fontSize = 14.sp)
        Text(text = value, color = DeepBlue, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AddRepairDialog(onDismiss: () -> Unit, onAdd: (String, Double) -> Unit) {
    var desc by remember { mutableStateOf("") }
    var costStr by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Reparación", fontWeight = FontWeight.Bold, color = DeepBlue) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción de avería/arreglo") })
                TextField(value = costStr, onValueChange = { costStr = it }, label = { Text("Coste de la reparación (€)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                val cleanCost = costStr.toDoubleOrNull() ?: 0.0
                if (desc.isNotEmpty()) {
                    onAdd(desc, cleanCost)
                }
            }) {
                Text("Registrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

// 7. Scan invoice smart scanner mockup/simulator flow
@Composable
fun ScanScreen(viewModel: AppViewModel, onDone: () -> Unit) {
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val draftProduct by viewModel.detectedProduct.collectAsStateWithLifecycle()

    var mockStep by remember { mutableStateOf("start") } // "start", "scanning", "result"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Onboarding scan details
        Text("Escanear Ticket o Factura", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
        Text(
            "Acerca el recibo para que el Asistente IA extraiga automáticamente la tienda, fecha, producto e importe.",
            fontSize = 14.sp,
            color = OutlineGrey,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (mockStep == "start") {
            // Camera simulator placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(DeepBlue),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = AccentGold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            mockStep = "scanning"
                            viewModel.startInvoiceScanning("mock_uri", null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TechIndigo),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Comenzar Escaneo Inteligente", color = Color.White)
                    }
                }
            }
        } else if (mockStep == "scanning") {
            // Scanning progress indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceLow),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    CircularProgressIndicator(color = TechIndigo, strokeWidth = 6.dp, progress = { scanProgress })
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("IA EN PROCESO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TechIndigo, letterSpacing = 2.sp)
                    Text("Digitalizando e identificando cobertura legal...", fontSize = 14.sp, color = OutlineGrey, textAlign = TextAlign.Center)
                    
                    if (scanProgress >= 1.0f || !isScanning) {
                        LaunchedEffect(Unit) {
                            mockStep = "result"
                        }
                    }
                }
            }
        } else {
            // Mock output parsed result state form
            val draft = draftProduct ?: createDefaultDraftFallback()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TechIndigo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Información detectada por IA", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TechIndigo)
                    }

                    TextField(
                        value = draft.merchant,
                        onValueChange = {},
                        label = { Text("Tienda") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false
                    )

                    TextField(
                        value = draft.productName,
                        onValueChange = {},
                        label = { Text("Producto") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = formatPrice(draft.amount),
                            onValueChange = {},
                            label = { Text("Precio") },
                            modifier = Modifier.weight(1f),
                            enabled = false
                        )
                        TextField(
                            value = draft.purchaseDate,
                            onValueChange = {},
                            label = { Text("Fecha") },
                            modifier = Modifier.weight(1.5f),
                            enabled = false
                        )
                    }

                    // Warranty parsed recommendation label banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SecondaryFixedCard)
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(TechIndigo),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Garantía detectada", fontSize = 11.sp, color = OnSecondaryFixed)
                                Text("3 Años de Protección legal", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = OnSecondaryFixed)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action triggers save
            Button(
                onClick = {
                    viewModel.saveDetectedProduct()
                    onDone()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("submit_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = DeepBlue)
            ) {
                Text("Guardar e incorporar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Button(
                onClick = {
                    viewModel.clearScanner()
                    mockStep = "start"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceLow)
            ) {
                Text("Reintentar Escaneo", fontSize = 15.sp, color = DeepBlue)
            }
        }
    }
}

private fun createDefaultDraftFallback() = com.example.ui.viewmodel.ProductDraft(
    merchant = "Apple Store",
    productName = "iPhone 15 Pro Max - 256GB",
    purchaseDate = "12 Oct 2023",
    amount = 1459.00,
    invoiceNumber = "MM123456",
    warrantyYears = 3
)

// 8. claim generate draft screens
@Composable
fun ClaimScreen(viewModel: AppViewModel, onDone: () -> Unit) {
    val activeProduct by viewModel.activeProduct.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isClaimGenerating.collectAsStateWithLifecycle()
    val claimDraft by viewModel.currentClaimDraft.collectAsStateWithLifecycle()
    val claimProgress by viewModel.claimProgress.collectAsStateWithLifecycle()

    val product = activeProduct ?: return

    var reason by remember { mutableStateOf("Fallo de batería / No carga") }
    var details by remember { mutableStateOf("") }

    val reasons = listOf(
        "Fallo de batería / No carga",
        "Problemas de conectividad Bluetooth",
        "Cancelación de ruido defectuosa",
        "Daño físico en la diadema",
        "Otro"
    )

    var showDropdown by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navControllerBack(viewModel) }, modifier = Modifier.background(SurfaceLow, CircleShape).size(36.dp)) {
                Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Volver")
            }
            Text("Reclamación Inteligente", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
            Spacer(modifier = Modifier.width(36.dp))
        }

        if (isGenerating) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceLow),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    CircularProgressIndicator(color = TechIndigo, strokeWidth = 6.dp, progress = { claimProgress })
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Generando reclamación optimizada...", fontSize = 15.sp, color = TechIndigo, fontWeight = FontWeight.Bold)
                    Text("Negociando coberturas con legislación de consumo...", fontSize = 12.sp, color = OutlineGrey)
                }
            }
        } else if (claimDraft == null) {
            // Form to input details
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Producto Seleccionado", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OutlineGrey)
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(SurfaceLow), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Laptop, contentDescription = null, tint = TechIndigo)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(product.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepBlue)
                            Text("Brand: ${product.brand}", fontSize = 12.sp, color = OutlineGrey)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Motivo de la reclamación", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OnSurfaceText)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(SurfaceLow, RoundedCornerShape(50))
                            .clickable { showDropdown = true }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(reason, fontSize = 14.sp, color = OnSurfaceText, fontWeight = FontWeight.Medium)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }

                    if (showDropdown) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .border(1.dp, SurfaceContainer, RoundedCornerShape(12.dp))
                        ) {
                            reasons.forEach { r ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            reason = r
                                            showDropdown = false
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(r, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    Text("Detalles Adicionales", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OnSurfaceText)
                    TextField(
                        value = details,
                        onValueChange = { details = it },
                        placeholder = { Text("Describe brevemente el problema...") },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = SurfaceLow,
                            unfocusedContainerColor = SurfaceLow,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.generateClaimDraft(product, reason, details) },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("submit_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TechIndigo)
            ) {
                Text("Generar Borrador Inteligente", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        } else {
            // Render compiled AI email draft screenshot
            val draft = claimDraft!!

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeepBlue)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Borrador Inteligente", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        IconButton(onClick = { viewModel.clearClaimDraft() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Regenerar", tint = Color.White)
                        }
                    }

                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Para: ${draft.recipient}", fontSize = 12.sp, color = OutlineGrey)
                        Text("Asunto: ${draft.subject}", fontSize = 12.sp, color = OutlineGrey)
                        Divider()
                        Text(
                            text = draft.body,
                            fontSize = 13.sp,
                            color = OnSurfaceText,
                            lineHeight = 18.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    viewModel.submitClaim()
                    onDone()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("submit_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TechIndigo)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enviar Reclamación", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = SecondaryFixedCard.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = OnSecondaryFixed)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Tu derecho está protegido", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OnSecondaryFixed)
                        Text(
                            "Garantía Digital supervisará este proceso. Si no recibes respuestas, escalaremos el caso automáticamente.",
                            fontSize = 11.sp,
                            color = OnSecondaryFixed.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

fun navControllerBack(viewModel: AppViewModel) {
    viewModel.clearClaimDraft()
}

// 9. Premium paywall Screen (Monetización)
@Composable
fun PaywallScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Header close row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.background(SurfaceLow, CircleShape).size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
                Text("Garantía Digital", fontWeight = FontWeight.Bold, color = DeepBlue)
                Spacer(modifier = Modifier.width(36.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Premium Visual Gradient Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(32.dp))
                    .background(Brush.linearGradient(listOf(DeepBlue, Color(0xFF1A1F2C))))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AccentGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = OnSurfaceText, modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Desbloquea el Máximo Potencial", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("La experiencia completa para gestionar tus activos con inteligencia y seguridad total.", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(24.dp))

                    // Feature highlights list
                    PremiumFeatureRow(title = "Productos ilimitados", subtitle = "Sin restricciones de almacenamiento")
                    PremiumFeatureRow(title = "IA Avanzada", subtitle = "Predicciones y análisis inteligente")
                    PremiumFeatureRow(title = "Importación Gmail", subtitle = "Sincroniza facturas automáticamente")
                    PremiumFeatureRow(title = "Historial de Reparaciones", subtitle = "Seguimiento técnico detallado")
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Price tags
            Text("4,99 € / mes", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = DeepBlue)
            Text("Cancela en cualquier momento desde los ajustes.", fontSize = 12.sp, color = OutlineGrey)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Activation triggers
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = {
                    viewModel.togglePremium()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("premium_upgrade_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TechIndigo)
            ) {
                Text(
                    text = if (isPremium) "Volver al plan gratuito" else "Actualizar a Premium",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Badges row
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = OutlineGrey, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pago Seguro", fontSize = 11.sp, color = OutlineGrey)
                }
                Box(modifier = Modifier.size(width = 1.dp, height = 12.dp).background(OutlineGrey))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = OutlineGrey, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Certificado Digital", fontSize = 11.sp, color = OutlineGrey)
                }
            }
        }
    }
}

@Composable
fun PremiumFeatureRow(title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
        }
    }
}

// Bottom navigation pill component
@Composable
fun BottomNavBar(currentRoute: String, onNavigate: (String) -> Unit) {
    NavigationBar(
        containerColor = Color.White.copy(alpha = 0.95f),
        modifier = Modifier.height(72.dp),
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            selected = currentRoute == "dashboard",
            onClick = { onNavigate("dashboard") },
            icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
            label = { Text("Inicio", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = TechIndigo,
                selectedTextColor = TechIndigo,
                unselectedIconColor = OutlineGrey,
                unselectedTextColor = OutlineGrey,
                indicatorColor = TechIndigo.copy(alpha = 0.15f)
            )
        )

        NavigationBarItem(
            selected = currentRoute == "calendar",
            onClick = { onNavigate("calendar") },
            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Calendario") },
            label = { Text("Calendario", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = TechIndigo,
                selectedTextColor = TechIndigo,
                unselectedIconColor = OutlineGrey,
                unselectedTextColor = OutlineGrey,
                indicatorColor = TechIndigo.copy(alpha = 0.15f)
            )
        )

        NavigationBarItem(
            selected = currentRoute == "assistant",
            onClick = { onNavigate("assistant") },
            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Asistente") },
            label = { Text("Asistente", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = TechIndigo,
                selectedTextColor = TechIndigo,
                unselectedIconColor = OutlineGrey,
                unselectedTextColor = OutlineGrey,
                indicatorColor = TechIndigo.copy(alpha = 0.15f)
            )
        )
    }
}
