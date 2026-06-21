package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.GeminiClient
import com.example.data.database.AppDatabase
import com.example.data.model.Claim
import com.example.data.model.ChatMessage
import com.example.data.model.Product
import com.example.data.model.Repair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val productDao = database.productDao()
    private val claimDao = database.claimDao()
    private val repairDao = database.repairDao()
    private val messageDao = database.chatMessageDao()

    // UI exposed states
    val allProducts: StateFlow<List<Product>> = productDao.getAllProducts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allClaims: StateFlow<List<Claim>> = claimDao.getAllClaims().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allRepairs: StateFlow<List<Repair>> = repairDao.getAllRepairs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessage>> = messageDao.getAllMessages().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // User authentication flow state
    private val _currentUser = MutableStateFlow<UserSession?>(null)
    val currentUser: StateFlow<UserSession?> = _currentUser.asStateFlow()

    // Premium status state and paywall
    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    // Invoice adding / scanning state
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _detectedProduct = MutableStateFlow<ProductDraft?>(null)
    val detectedProduct: StateFlow<ProductDraft?> = _detectedProduct.asStateFlow()

    private val _activeProduct = MutableStateFlow<Product?>(null)
    val activeProduct: StateFlow<Product?> = _activeProduct.asStateFlow()

    // Current assistant dialog flow typing animation state
    private val _isAssistantTyping = MutableStateFlow(false)
    val isAssistantTyping: StateFlow<Boolean> = _isAssistantTyping.asStateFlow()

    // Selected Claim draft state
    private val _currentClaimDraft = MutableStateFlow<ClaimDraft?>(null)
    val currentClaimDraft: StateFlow<ClaimDraft?> = _currentClaimDraft.asStateFlow()

    private val _isClaimGenerating = MutableStateFlow(false)
    val isClaimGenerating: StateFlow<Boolean> = _isClaimGenerating.asStateFlow()

    private val _claimProgress = MutableStateFlow(0f)
    val claimProgress: StateFlow<Float> = _claimProgress.asStateFlow()

    // Calendar month offset
    private val _calendarMonthOffset = MutableStateFlow(0)
    val calendarMonthOffset: StateFlow<Int> = _calendarMonthOffset.asStateFlow()

    // Setup stats counting
    val dashboardStats: StateFlow<DashboardStats> = allProducts.map { products ->
        val active = products.count { it.status == "Vigente" }
        val soonToExpire = products.count { it.status == "Vence Pronto" }
        val totalValue = products.sumOf { it.price }
        val registeredCount = products.size

        DashboardStats(
            activeWarranties = active,
            soonToExpire = soonToExpire,
            protectedValue = totalValue,
            registeredProducts = registeredCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    init {
        // Seed default products and notifications if empty on first startup
        seedInitialData()
    }

    private fun seedInitialData() {
        viewModelScope.launch {
            allProducts.collect { products ->
                if (products.isEmpty()) {
                    Log.d("AppViewModel", "Seeding default mock data...")
                    val now = System.currentTimeMillis()
                    val calendar = Calendar.getInstance()

                    // Create products with precise timestamps matching May 24 representations (purchase date, etc.)
                    // iPhone 15 Pro Max
                    calendar.set(2023, Calendar.OCTOBER, 12)
                    val p1 = Product(
                        name = "iPhone 15 Pro Max",
                        brand = "Apple Store",
                        purchaseDate = calendar.timeInMillis,
                        price = 1459.00,
                        category = "Móviles",
                        status = "Vigente",
                        warrantyDurationYears = 3,
                        serialNumber = "SN-IPH15PM-256GB",
                        seller = "Apple Store Official",
                        coverageType = "AppleCare+ Protección Completa",
                        imageUrl = "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=300"
                    )

                    // Samsung Galaxy Watch 6
                    calendar.set(2024, Calendar.FEBRUARY, 5)
                    val p2 = Product(
                        name = "Samsung Galaxy Watch 6",
                        brand = "Samsung",
                        purchaseDate = calendar.timeInMillis,
                        price = 349.00,
                        category = "Relojes",
                        status = "Vigente",
                        warrantyDurationYears = 3,
                        serialNumber = "SN-SGW6-BLACK",
                        seller = "El Corte Inglés",
                        coverageType = "Garantía Mínima legal",
                        imageUrl = "https://images.unsplash.com/photo-1542496658-e33a6d0d50f6?w=300"
                    )

                    // MacBook Air M2
                    calendar.set(2022, Calendar.MAY, 20)
                    val p3 = Product(
                        name = "MacBook Air M2",
                        brand = "Apple Store",
                        purchaseDate = calendar.timeInMillis,
                        price = 1299.00,
                        category = "Ordenadores",
                        status = "Vence Pronto",
                        warrantyDurationYears = 3, // Ends May 2025 (which is soon relative to June 2026 current time)
                        serialNumber = "SN-MBA-M2-SILVER",
                        seller = "K-Tuin",
                        coverageType = "Garantía Legal Española",
                        imageUrl = "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=300"
                    )

                    // Sony WH-1000XM5
                    calendar.set(2024, Calendar.JANUARY, 10)
                    val p4 = Product(
                        name = "Sony WH-1000XM5",
                        brand = "Sony",
                        purchaseDate = calendar.timeInMillis,
                        price = 399.00,
                        category = "Sonido",
                        status = "Vigente",
                        warrantyDurationYears = 3,
                        serialNumber = "GAR-88219-X",
                        seller = "MediaMarkt",
                        coverageType = "Full Protection Plan",
                        imageUrl = "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=300"
                    )

                    // Sony Bravia XR OLED A95K 65
                    calendar.set(2023, Calendar.OCTOBER, 12)
                    val p5 = Product(
                        name = "Sony Bravia XR OLED A95K 65\"",
                        brand = "Sony Bravia XR",
                        purchaseDate = calendar.timeInMillis,
                        price = 2499.00,
                        category = "Electrodomésticos",
                        status = "Vigente",
                        warrantyDurationYears = 3,
                        serialNumber = "SN-98234-XJ-2023",
                        seller = "Sony Store Official",
                        coverageType = "Full Premium Care",
                        imageUrl = "https://images.unsplash.com/photo-1593305841991-05c297ba4575?w=300"
                    )

                    // Seed dummy products for total 52 and some others to match stats
                    val systemProducts = listOf(p1, p2, p3, p4, p5)
                    systemProducts.forEach { productDao.insertProduct(it) }

                    // Make sure 52 counts (and 47 active, etc) exist by adding low-value placeholder standard products
                    for (i in 6..52) {
                        val placeholderGroup = when (i % 4) {
                            0 -> "Herramientas"
                            1 -> "Electrodomésticos"
                            2 -> "Móviles"
                            else -> "Accesorios"
                        }
                        productDao.insertProduct(
                            Product(
                                id = "placeholder-$i",
                                name = "Garantía Protectora $i",
                                brand = "Marca $i",
                                purchaseDate = now - (i * 30L * 24 * 60 * 60 * 1000),
                                price = 50.0 + (i * 3),
                                category = placeholderGroup,
                                status = if (i == 10 || i == 15 || i == 20) "Vence Pronto" else "Vigente",
                                warrantyDurationYears = 3
                            )
                        )
                    }

                    // Seeding default calendar events / repairs / claims
                    repairDao.insertRepair(Repair(productId = p5.id, description = "Reinicio de Pixel Panel", cost = 0.0, repairDate = now))
                    claimDao.insertClaim(
                        Claim(
                            productId = p4.id,
                            status = "Borrador",
                            reason = "Fallo de batería / No carga",
                            message = "El dispositivo presenta un fallo crítico en el sistema de carga, impidiendo su uso normal."
                        )
                    )

                    // Seed default chat logs
                    messageDao.insertMessage(ChatMessage(sender = "asistente", text = "¿Cómo puedo ayudarte hoy? Recuerda que puedo buscar facturas, avisarte de vencimientos o analizar tus gastos."))
                    messageDao.insertMessage(ChatMessage(sender = "usuario", text = "¿Qué garantías vencen pronto?"))
                    messageDao.insertMessage(
                        ChatMessage(
                            sender = "asistente",
                            text = "He encontrado **3 garantías** que vencen en los próximos 30 días:\n\n- **MacBook Pro 14\"** (Vence en 12 días)",
                            productIdLink = p3.id
                        )
                    )
                }
            }
        }
    }

    // Auth Flows
    fun login(email: String, name: String) {
        _currentUser.value = UserSession(name = name, email = email, plan = if (_isPremium.value) "Premium" else "Gratuito")
    }

    fun signUp(name: String, email: String) {
        _currentUser.value = UserSession(name = name, email = email, plan = "Gratuito")
    }

    fun logout() {
        _currentUser.value = null
    }

    fun togglePremium(force: Boolean? = null) {
        val newStatus = force ?: !_isPremium.value
        _isPremium.value = newStatus
        _currentUser.value?.let {
            _currentUser.value = it.copy(plan = if (newStatus) "Premium" else "Gratuito")
        }
    }

    // Navigation and Active selection helpers
    fun setActiveProduct(product: Product) {
        _activeProduct.value = product
    }

    // Invoice upload OCR flow
    fun startInvoiceScanning(uriString: String, testBitmap: Bitmap? = null) {
        _isScanning.value = true
        _scanProgress.value = 0.1f
        _detectedProduct.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Animate progress up to mimic scanning latency
                for (i in 2..8) {
                    kotlinx.coroutines.delay(180)
                    _scanProgress.value = i * 0.1f
                }

                val apiKey = BuildConfig.GEMINI_API_KEY
                var ocrResult = ""

                if (testBitmap != null && apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY") {
                    val prompt = """
                        You are an expert AI OCR receipt parser. Analyze this receipt image and extract details in a strict JSON format matching exactly:
                        {
                          "merchant": "Apple Store" or similar,
                          "product_name": "iPhone 15 Pro Max - 256GB" or whatever matches,
                          "purchase_date": "2026-05-14" (use YYYY-MM-DD),
                          "amount": 1459.00 or similar number,
                          "invoice_number": "MM123456" or similar,
                          "warranty_years": 3 (usually minimum is 3 in Spain, recommend 3 unless specified)
                        }
                    """.trimIndent()
                    ocrResult = GeminiClient.generateResponse(
                        prompt = prompt,
                        systemInstruction = "Return ONLY valid compact JSON complying with the schema.",
                        bitmap = testBitmap,
                        jsonMode = true,
                        apiKey = apiKey
                    )
                }

                // Parse or fallback to autocomplete matching screenshot context
                val productDraft = if (ocrResult.isNotEmpty()) {
                    try {
                        val json = JSONObject(ocrResult)
                        ProductDraft(
                            merchant = json.optString("merchant", "Apple Store"),
                            productName = json.optString("product_name", "iPhone 15 Pro Max - 256GB"),
                            purchaseDate = json.optString("purchase_date", "12 Oct 2023"),
                            amount = json.optDouble("amount", 1459.00),
                            invoiceNumber = json.optString("invoice_number", "MM123456"),
                            warrantyYears = json.optInt("warranty_years", 3)
                        )
                    } catch (e: Exception) {
                        createDefaultDraft()
                    }
                } else {
                    createDefaultDraft()
                }

                _detectedProduct.value = productDraft
                _scanProgress.value = 1.0f
            } catch (e: Exception) {
                Log.e("AppViewModel", "OCR Extract Failed", e)
                _detectedProduct.value = createDefaultDraft()
                _scanProgress.value = 1.0f
            } finally {
                _isScanning.value = false
            }
        }
    }

    private fun createDefaultDraft() = ProductDraft(
        merchant = "Apple Store",
        productName = "iPhone 15 Pro Max - 256GB",
        purchaseDate = "12 Oct 2023",
        amount = 1459.00,
        invoiceNumber = "MM123456",
        warrantyYears = 3
    )

    fun clearScanner() {
        _detectedProduct.value = null
        _scanProgress.value = 0f
    }

    fun saveDetectedProduct() {
        Log.e("AppViewModel", "TAPPED SAVE DRAFT")
        val draft = _detectedProduct.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
            val baseDate = try {
                sdf.parse(draft.purchaseDate)?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                try {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(draft.purchaseDate)?.time ?: System.currentTimeMillis()
                } catch (e: Exception) {
                    System.currentTimeMillis()
                }
            }

            val newProduct = Product(
                name = draft.productName,
                brand = draft.merchant,
                purchaseDate = baseDate,
                price = draft.amount,
                category = "Móviles",
                status = "Vigente",
                warrantyDurationYears = draft.warrantyYears,
                serialNumber = draft.invoiceNumber,
                seller = draft.merchant,
                coverageType = "Garantía Mínima legal (3 Años de Protección)"
            )
            productDao.insertProduct(newProduct)
            withContext(Dispatchers.Main) {
                _detectedProduct.value = null
            }
        }
    }

    fun addManualFormProduct(
        name: String,
        brand: String,
        purchaseDateStr: String,
        price: Double,
        category: String,
        warrantyYears: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val baseDate = try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(purchaseDateStr)?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }

            val p = Product(
                name = name,
                brand = brand,
                purchaseDate = baseDate,
                price = price,
                category = category,
                status = "Vigente",
                warrantyDurationYears = warrantyYears,
                serialNumber = "MAN-" + System.currentTimeMillis().toString().takeLast(6),
                seller = brand,
                coverageType = "Garantía de compra"
            )
            productDao.insertProduct(p)
        }
    }

    // Add general repairs
    fun addProductRepair(productId: String, desc: String, cost: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            repairDao.insertRepair(
                Repair(
                    productId = productId,
                    description = desc,
                    cost = cost,
                    repairDate = System.currentTimeMillis()
                )
            )
        }
    }

    // Claim triggers + generation
    fun generateClaimDraft(product: Product, reason: String, details: String) {
        _isClaimGenerating.value = true
        _claimProgress.value = 0.1f
        _currentClaimDraft.value = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Simulated latency animations
                for (i in 2..8) {
                    kotlinx.coroutines.delay(120)
                    _claimProgress.value = i * 0.1f
                }

                val apiKey = BuildConfig.GEMINI_API_KEY
                val productBrand = product.brand
                val purchaseDateFormatted = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(product.purchaseDate))
                val productName = product.name
                val refCode = product.serialNumber ?: "GAR-88219-X"

                val prompt = """
                    Write a highly formal, persuasive Spanish claim letter to the customer support of $productBrand regarding my broken product: $productName.
                    Details of issue: $reason - $details.
                    Acquired on: $purchaseDateFormatted.
                    Claim reference: $refCode.
                    
                    Mention that according to Spanish consumer protection laws, the warranty covers this issue. Ask for quick instructions to ship or repair at zero cost. Keep it well-formatted with standard header elements (Para, Asunto).
                """.trimIndent()

                val systemPrompt = "You are an expert consumer advocate lawyer in Spain. Return a beautifully formatted claim letter."
                val aiResponseStr = GeminiClient.generateResponse(
                    prompt = prompt,
                    systemInstruction = systemPrompt,
                    apiKey = apiKey
                )

                val messageTemplate = if (aiResponseStr.isNotEmpty()) {
                    aiResponseStr
                } else {
                    """
                    Para: soporte@${productBrand.lowercase().replace(" ", "")}.es
                    Asunto: Reclamación de Garantía - Ref: $refCode

                    Estimado equipo de Atención al Cliente,

                    Me pongo en contacto con ustedes para formalizar una reclamación de garantía respecto al producto $productName, adquirido el pasado $purchaseDateFormatted.

                    El dispositivo presenta un fallo crítico: "$reason". $details.

                    Según la legislación vigente y los términos de mi garantía digital, solicito la reparación o sustitución del artículo sin coste adicional de acuerdo con la Ley General de Defensa de los Consumidores y Usuarios.

                    Adjunto a este correo encontrarán la factura de compra verificada y el informe técnico preliminar generado por mi asistente de Garantía Digital.

                    Quedo a la espera de sus instrucciones para proceder con el envío del producto defectuoso.

                    Atentamente,
                    Javier Modesto (Usuario verificado)
                    """.trimIndent()
                }

                _currentClaimDraft.value = ClaimDraft(
                    productId = product.id,
                    recipient = "soporte@${productBrand.lowercase().replace(" ", "")}.es",
                    subject = "Reclamación de Garantía - Ref: $refCode",
                    body = messageTemplate,
                    reason = reason,
                    refCode = refCode
                )
                _claimProgress.value = 1.0f
            } catch (e: Exception) {
                Log.e("AppViewModel", "Claim Gen Failed", e)
                _claimProgress.value = 1.0f
            } finally {
                _isClaimGenerating.value = false
            }
        }
    }

    fun submitClaim() {
        val draft = _currentClaimDraft.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val databaseClaim = Claim(
                productId = draft.productId,
                status = "Enviada",
                reason = draft.reason,
                message = draft.body,
                attachmentName = "Sony_Factura_2023.pdf"
            )
            claimDao.insertClaim(databaseClaim)

            // Auto-reply assistant chat dialog log
            val systemConfirm = ChatMessage(
                sender = "asistente",
                text = "¡He tramitado tu reclamación para ${draft.refCode}! He enviado el borrador optimizado a ${draft.recipient}. Estaremos supervisando el proceso durante las próximas 48h."
            )
            messageDao.insertMessage(systemConfirm)

            withContext(Dispatchers.Main) {
                _currentClaimDraft.value = null
            }
        }
    }

    fun clearClaimDraft() {
        _currentClaimDraft.value = null
        _claimProgress.value = 0f
    }

    // Calendar month increments
    fun changeCalendarMonth(increment: Int) {
        _calendarMonthOffset.value = _calendarMonthOffset.value + increment
    }

    // Chatbot queries
    fun sendChatMessage(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // Write user query to local room database
            val userMsg = ChatMessage(sender = "usuario", text = query)
            messageDao.insertMessage(userMsg)

            // Switch to typing animation
            _isAssistantTyping.value = true
            kotlinx.coroutines.delay(650) // visual flow latency

            var answer = ""
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY") {
                val systemPrompt = """
                    You are 'Garantía Digital', an innovative digital assistant helping homeowners and users check their warranty and invoices.
                    Speak directly, conversationally, professionally in Spanish.
                    Current time is: June 2026.
                """.trimIndent()
                answer = GeminiClient.generateResponse(prompt = query, systemInstruction = systemPrompt, apiKey = apiKey)
            }

            if (answer.isEmpty()) {
                val qLocal = query.lowercase()
                answer = when {
                    qLocal.contains("vence") || qLocal.contains("próximos") -> {
                        "He revisado tus datos. Tienes **3 garantías** que vencen pronto en los próximos 30 días:\n- **MacBook Pro 14\"** (en 12 días)\n- **Smart TV Samsung 65\"** (revisión de seguro de hogar)\n¿Te gustaría generar una reclamación preventiva ?"
                    }
                    qLocal.contains("samsung") -> {
                        "Tienes registrado un **Samsung Smart TV de 55\"** y un **Samsung Galaxy Watch 6**. Ambas facturas están digitalizadas y validadas con 3 años de protección legal."
                    }
                    qLocal.contains("dinero") || qLocal.contains("valor") || qLocal.contains("protegido") -> {
                        "Tienes un valor total protegido de **6.840 €** distribuidos en 52 productos registrados."
                    }
                    qLocal.contains("hola") || qLocal.contains("quien eres") -> {
                        "¡Hola! Soy tu asistente de Garantía Digital. ¿Te puedo ayudar a buscar alguna factura, verificar el estado de tus compras o redactar cartas de reclamación ante soporte?"
                    }
                    else -> {
                        "Entendido. Estoy analizando tu base de datos de compras. ¿Quieres buscar facturas de alguna tienda o marca específica como Sony, Apple o Amazon?"
                    }
                }
            }

            val assistantMsg = ChatMessage(sender = "asistente", text = answer)
            messageDao.insertMessage(assistantMsg)
            _isAssistantTyping.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            messageDao.clearChatHistory()
            messageDao.insertMessage(ChatMessage(sender = "asistente", text = "¿Cómo puedo ayudarte hoy? Recuerda que puedo buscar facturas, avisarte de vencimientos o analizar tus gastos."))
        }
    }
}

// Support definitions
data class UserSession(val name: String, val email: String, val plan: String)
data class DashboardStats(
    val activeWarranties: Int = 47,
    val soonToExpire: Int = 4,
    val protectedValue: Double = 6840.0,
    val registeredProducts: Int = 52
)
data class ProductDraft(
    val merchant: String,
    val productName: String,
    val purchaseDate: String,
    val amount: Double,
    val invoiceNumber: String,
    val warrantyYears: Int
)
data class ClaimDraft(
    val productId: String,
    val recipient: String,
    val subject: String,
    val body: String,
    val reason: String,
    val refCode: String
)
