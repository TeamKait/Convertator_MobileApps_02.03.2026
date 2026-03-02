package com.example.converter

import android.icu.text.DecimalFormat
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Text
import java.net.URL
import java.nio.charset.Charset
import javax.xml.parsers.DocumentBuilderFactory

class MainActivity : AppCompatActivity() {
    private val url = "https://cbr.ru/scripts/XML_daily.asp?date_req=02/03/2026"
    private lateinit var rates: List<ExchangeRate>
    private lateinit var rateSelect: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        rateSelect = findViewById(R.id.inSelect)

        lifecycleScope.launch {
            try {
                val xmlData = loadDataFromNet()
                rates = parseRates(xmlData)
                setupSpinner(rates)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val moneyInput = findViewById<TextInputEditText>(R.id.moneyInput)
        val calcButton = findViewById<Button>(R.id.calcButton)
        val resultText = findViewById<TextView>(R.id.resultText)

        calcButton.setOnClickListener{
            var rublesString = moneyInput.text.toString()
            var rubles: Float

            try{
                rubles = rublesString.toFloat()
            } catch (e: Exception){
                Toast.makeText(this, "Введите число", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            resultText.text = DecimalFormat("0.00").format(rubles / rates[rateSelect.selectedItemPosition].inRubles)
        }
    }

    private suspend fun loadDataFromNet(): String = withContext(Dispatchers.IO) {
        URL(url).readText(Charset.forName("windows-1251"))
    }

    private fun parseRates(xml: String): List<ExchangeRate> {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val doc: Document = builder.parse(xml.byteInputStream())

        val nodes = doc.getElementsByTagName("Valute")
        val resultList = mutableListOf<ExchangeRate>()

        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            val charCode = element.getElementsByTagName("CharCode").item(0).textContent
            val valueRaw = element.getElementsByTagName("Value").item(0).textContent
            val value = valueRaw.replace(",", ".").toFloat()

            resultList.add(ExchangeRate(charCode, value))
        }
        return resultList
    }

    private fun setupSpinner(rates: List<ExchangeRate>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, rates)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        rateSelect.adapter = adapter
    }
}

data class ExchangeRate(val name: String, val inRubles: Float) {
    override fun toString(): String = "$name ($inRubles ₽)"
}