package com.moexmonitor.app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.lifecycleScope
import com.moexmonitor.app.data.api.moex.MoexApi
import com.moexmonitor.app.data.api.moex.mapper.BestSecurityCandidateMapper
import com.moexmonitor.app.data.api.moex.mapper.RawCurrentSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentBondMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToCurrentShareMapper
import com.moexmonitor.app.data.api.moex.mapper.RawToSearchSecurityMapper
import com.moexmonitor.app.data.api.moex.mapper.RawSecurityResponseMapper
import com.moexmonitor.app.data.api.moex.mapper.SearchSecurityCandidateResolver
import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.data.datasource.remote.StockType
import com.moexmonitor.app.ui.theme.MoexMonitorTheme
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoexMonitorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Button(
                        onClick = { doSomeThing() },
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        Text(text = "Click me")
                    }
                }
            }
        }
    }

    private fun doSomeThing() {
        lifecycleScope.launch {
            val isinList = listOf(ISIN_SBER, ISIN_OFZ, ISIN_CORPORATE)
            for (isin in isinList) {
                val result = MoexRemoteDataSource.getStockInfoByIsin(isin)
                if (result is AppResult.Success) {
                    when (result.data) {
                        is StockResponseResult.ShareResponseResult -> {
                            val shareInfo = result.data.shareResponse
                            println("share info for: $isin is $shareInfo")
                        }

                        is StockResponseResult.BondResponseResult -> {
                            val bondInfo = result.data.bondResponse
                            println("bond info for: $isin is $bondInfo")
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "MainActivity"
        const val ISIN_SBER = "RU0009029540" // "RU000A108EH4"
        const val ISIN_OFZ = "RU000A108EH4"
        const val ISIN_CORPORATE = "RU000A10DS74"
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MoexMonitorTheme {
        Greeting("Android")
    }
}