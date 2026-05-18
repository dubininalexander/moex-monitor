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
import com.moexmonitor.app.data.api.moex.mapper.RawToSearchSecurityMapper
import com.moexmonitor.app.data.api.moex.mapper.SearchSecurityCandidateResolver
import com.moexmonitor.app.data.api.moex.mapper.RawSecurityResponseMapper
import com.moexmonitor.app.ui.theme.MoexMonitorTheme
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
            runCatching {
                withContext(Dispatchers.IO) {
                    MoexApi.apiService.getBaseInfoByIsin(isin = TEST_ISIN)
                }
            }.onSuccess { response ->
//                val body = response.body()?.string().orEmpty()
//                val preview = body.take(1_000)

                val raw = RawSecurityResponseMapper.bodyResponseToRaw(response.body()!!)
                val secList = RawToSearchSecurityMapper.rawToSearch(raw)
                val bestCand = SearchSecurityCandidateResolver.findBestCandidate(TEST_ISIN, secList)
                val securityResponse = bestCand?.run {
                    BestSecurityCandidateMapper.bestSecurityCandidateToSecurityResponse(bestCand)
                }
                println("MOEX response code=${response.code()} columns=${raw.columns} data=${raw.data}")
                println("sec list: $secList")
                println("best cand: $bestCand")
                println("sec response : $securityResponse")
            }.onFailure { error ->
                Log.e(TAG, "MOEX test call failed", error)
                println("MOEX test call failed: ${error.message}")
            }
        }
    }

    private companion object {
        const val TAG = "MainActivity"
        const val TEST_ISIN = "RU000A108EH4" //"RU0009029540"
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