package com.example.thesuerplus

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class CheckoutActivity : AppCompatActivity() {

    private lateinit var restaurantCart: RestaurantCart
    private var selectedPaymentMethod: String = "tarjeta"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.apply {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                statusBarColor = ContextCompat.getColor(this@CheckoutActivity, R.color.primary_dark)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }

        setContentView(R.layout.activity_checkout_activity)

        val restaurantId = intent.getStringExtra("RESTAURANT_ID")
        restaurantCart = ShoppingCartManager.getCartForRestaurant(restaurantId ?: "") ?: run {
            Toast.makeText(this, "Carrito vacío", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()
        setupOrderSummary()
        setupPaymentMethods()
        setupPaymentForm()
        setupConfirmButton()
    }

    private fun setupToolbar() {
        val backButton = findViewById<ImageView>(R.id.backButton)
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupOrderSummary() {
        try {
            val restaurantName = findViewById<TextView>(R.id.restaurantNameSummary)
            val subtotalText = findViewById<TextView>(R.id.subtotalText)
            val taxText = findViewById<TextView>(R.id.taxText)
            val deliveryText = findViewById<TextView>(R.id.deliveryText)
            val totalText = findViewById<TextView>(R.id.totalText)
            val itemsContainer = findViewById<LinearLayout>(R.id.itemsSummaryContainer)

            itemsContainer.removeAllViews()
            restaurantName.text = restaurantCart.restaurantName

            val subtotal = restaurantCart.totalPrice
            val tax = subtotal * 0.16
            val delivery = 15.0
            val total = subtotal + tax + delivery

            subtotalText.text = "$${String.format("%.2f", subtotal)}"
            taxText.text = "$${String.format("%.2f", tax)}"
            deliveryText.text = "$${String.format("%.2f", delivery)}"
            totalText.text = "$${String.format("%.2f", total)}"

            restaurantCart.items.forEach { item ->
                val itemView = layoutInflater.inflate(R.layout.item_checkout_product, itemsContainer, false)
                val nameText = itemView.findViewById<TextView>(R.id.itemNameCheckout)
                val quantityText = itemView.findViewById<TextView>(R.id.itemQuantityCheckout)
                val priceText = itemView.findViewById<TextView>(R.id.itemPriceCheckout)

                if (nameText != null && quantityText != null && priceText != null) {
                    nameText.text = item.packName
                    quantityText.text = "x${item.quantity}"
                    priceText.text = "$${String.format("%.2f", item.totalPrice)}"
                } else {
                    android.util.Log.e("CheckoutActivity", "Faltan TextViews en item_checkout_product")
                }
                itemsContainer.addView(itemView)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al cargar resumen: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    private fun setupPaymentMethods() {
        val cardMethod = findViewById<LinearLayout>(R.id.cardMethod)
        val cashMethod = findViewById<LinearLayout>(R.id.cashMethod)
        val cardCheck = findViewById<ImageView>(R.id.cardCheck)
        val cashCheck = findViewById<ImageView>(R.id.cashCheck)

        cardMethod.setOnClickListener {
            selectedPaymentMethod = "tarjeta"
            cardCheck.visibility = View.VISIBLE
            cashCheck.visibility = View.INVISIBLE
            findViewById<LinearLayout>(R.id.cardForm).visibility = View.VISIBLE
        }

        cashMethod.setOnClickListener {
            selectedPaymentMethod = "efectivo"
            cashCheck.visibility = View.VISIBLE
            cardCheck.visibility = View.INVISIBLE
            findViewById<LinearLayout>(R.id.cardForm).visibility = View.GONE
        }

        cardMethod.performClick()
    }

    private fun setupPaymentForm() {
        val cardNumber = findViewById<EditText>(R.id.cardNumberEditText)
        val cardExpiry = findViewById<EditText>(R.id.cardExpiryEditText)
        val cardCvv = findViewById<EditText>(R.id.cardCvvEditText)

        var isFormattingNumber = false

        cardNumber.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isFormattingNumber) return
                isFormattingNumber = true

                val raw = s.toString().replace(" ", "")
                if (raw.length > 0 && raw.length % 4 == 0 && raw.length < 16) {
                    val formatted = raw.chunked(4).joinToString(" ")
                    cardNumber.setText(formatted)
                    cardNumber.setSelection(formatted.length)
                } else if (raw.length <= 16) {
                    val clean = raw.replace(" ", "")
                    if (s.toString() != clean) {
                        cardNumber.setText(clean)
                        cardNumber.setSelection(clean.length)
                    }
                }

                isFormattingNumber = false
            }
        })

        var isFormattingExpiry = false

        cardExpiry.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isFormattingExpiry) return
                isFormattingExpiry = true

                val raw = s.toString().replace("/", "")
                if (raw.length >= 2) {
                    val month = raw.take(2)
                    val year = raw.drop(2).take(2)
                    val formatted = if (year.isNotEmpty()) "$month/$year" else month
                    if (formatted != s.toString()) {
                        cardExpiry.setText(formatted)
                        cardExpiry.setSelection(formatted.length)
                    }
                } else {

                    if (s.toString() != raw) {
                        cardExpiry.setText(raw)
                        cardExpiry.setSelection(raw.length)
                    }
                }

                isFormattingExpiry = false
            }
        })
    }
    private fun setupConfirmButton() {
        val confirmButton = findViewById<Button>(R.id.confirmPaymentButton)

        confirmButton.setOnClickListener {
            if (validateForm()) {
                processPayment()
            }
        }
    }

    private fun validateForm(): Boolean {
        if (selectedPaymentMethod == "tarjeta") {
            val cardNumber = findViewById<EditText>(R.id.cardNumberEditText).text.toString()
            val cardExpiry = findViewById<EditText>(R.id.cardExpiryEditText).text.toString()
            val cardCvv = findViewById<EditText>(R.id.cardCvvEditText).text.toString()

            if (cardNumber.replace(" ", "").length != 16) {
                Toast.makeText(this, "Número de tarjeta inválido", Toast.LENGTH_SHORT).show()
                return false
            }

            if (!cardExpiry.matches(Regex("(0[1-9]|1[0-2])/\\d{2}"))) {
                Toast.makeText(this, "Fecha inválida (formato MM/YY)", Toast.LENGTH_SHORT).show()
                return false
            }
            if (cardCvv.length != 3) {
                Toast.makeText(this, "CVV inválido (deben ser 3 dígitos)", Toast.LENGTH_SHORT).show()
                return false
            }
        }

        return true
    }

    private fun processPayment() {
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        progressBar.visibility = View.VISIBLE

        Handler().postDelayed({
            progressBar.visibility = View.GONE

            val order = createOrder()

            saveOrder(order)

            ShoppingCartManager.removeCart(restaurantCart.restaurantId)

            showSuccessDialog(order)

        }, 2000)
    }

    private fun createOrder(): Order {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        val orderNumber = (100000..999999).random().toString()

        val orderItems = restaurantCart.items.map { item ->
            OrderItem(
                name = item.packName,
                quantity = item.quantity,
                price = item.unitPrice,
                total = item.totalPrice
            )
        }

        // Calcular totales
        val subtotal = restaurantCart.totalPrice
        val tax = subtotal * 0.16
        val delivery = 15.0
        val total = subtotal + tax + delivery

        return Order(
            orderId = generateOrderId(),
            restaurantId = restaurantCart.restaurantId,
            restaurantName = restaurantCart.restaurantName,
            restaurantImage = "",
            items = orderItems,
            totalAmount = total,
            orderDate = currentDate,
            pickupTime = restaurantCart.items.firstOrNull()?.pickupWindow ?: "8:00 PM - 10:00 PM",
            status = if (selectedPaymentMethod == "efectivo") OrderStatus.PENDING else OrderStatus.CONFIRMED,
            paymentMethod = selectedPaymentMethod,
            orderNumber = orderNumber
        )
    }

    private fun generateOrderId(): String {
        return "ORD_${System.currentTimeMillis()}_${(1000..9999).random()}"
    }

    private fun saveOrder(order: Order) {
        val orders = OrdersManager.getOrders(this).toMutableList()
        orders.add(order)
        OrdersManager.saveOrders(this, orders)
    }

    private fun showSuccessDialog(order: Order) {
        AlertDialog.Builder(this)
            .setTitle("¡Pago Exitoso! 🎉")
            .setMessage("Tu orden #${order.orderNumber} ha sido confirmada.\n\n" +
                    "Recoger en: ${order.pickupTime}\n" +
                    "Total pagado: $${String.format("%.2f", order.totalAmount)}\n\n" +
                    "Gracias por tu compra. ¡Disfruta tu comida!")
            .setPositiveButton("Ver mis órdenes") { dialog, _ ->
                val intent = Intent(this, OrdersActivity::class.java)
                startActivity(intent)
                finishAffinity()
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }
}