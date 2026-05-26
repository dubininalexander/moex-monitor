package com.moexmonitor.app

import android.os.Bundle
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
import com.moexmonitor.app.data.db.AppDatabase
import com.moexmonitor.app.domain.repository.SecurityRepository
import com.moexmonitor.app.ui.theme.MoexMonitorTheme
import com.moexmonitor.app.util.result.AppResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var db: AppDatabase

    @Inject
    lateinit var repo: SecurityRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoexMonitorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Button(
                        onClick = { doSomeThing() },
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        Text(text = "Click me")
                    }
                }
            }
        }
    }

    private fun doSomeThing() {
        lifecycleScope.launch {
            withContext(Dispatchers.Default) {
                db.clearAllTables()

                repo.addSecurityByIsin(ISIN_SBER)
                repo.addSecurityByIsin(ISIN_OFZ)

                val secList = repo.getSavedSecurities()
                if (secList is AppResult.Success) {
                    println("sec list ${secList.data}")
                }

                val listResult = repo.refreshAllSecurities()
                when (listResult) {
                    is AppResult.Error -> {
                        println("Some error to refresh")
                    }

                    is AppResult.Success -> {
                        for (item in listResult.data) {
                            when (item) {
                                is AppResult.Error -> {
                                    println("Some error to refresh")
                                }

                                is AppResult.Success -> {
                                    val data = item.data
                                    println("updated val secId: ${data.secid}  price: ${data.lastPrice}")
                                }
                            }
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