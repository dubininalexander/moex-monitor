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
import androidx.room.Room
import com.moexmonitor.app.data.datasource.remote.MoexRemoteDataSource
import com.moexmonitor.app.data.datasource.remote.StockResponseResult
import com.moexmonitor.app.data.db.AppDatabase
import com.moexmonitor.app.data.db.dao.SavedSecurityDao
import com.moexmonitor.app.data.db.entity.SavedSecurityEntity
import com.moexmonitor.app.ui.theme.MoexMonitorTheme
import com.moexmonitor.app.util.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class MainActivity : ComponentActivity() {
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "security_entities"
        ).build()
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
            withContext(Dispatchers.Default) {
                db.clearAllTables()
                val dao = db.savedSecurityDao()
                val allStock1 = dao.getAllStocks()
                println("All stock(should be empty : $allStock1")

                dao.insertNewSecurity(
                    SavedSecurityEntity(
                        isin = ISIN_CORPORATE,
                        secid = "SBER",
                        shortName = "SBER",
                        fullName = "Сбербанк",
                        type = "common_share",
                        group = "stock_shares",
                        market = "shares",
                        primaryBoardId = "TQBR",
                        marketPriceBoardId = "TQBR",
                        effectiveBoardId = "TQBR",
                        addedAt = System.currentTimeMillis(),
                        lastResolvedAt = System.currentTimeMillis(),
                    )
                )

                val allStock2 = dao.getAllStocks()
                println("All stock2(should be 1 entry : $allStock2")

                dao.insertNewSecurity(
                    SavedSecurityEntity(
                        isin = ISIN_OFZ,
                        secid = "OFZ",
                        shortName = "OFZ",
                        fullName = "OFZ",
                        type = "common_share",
                        group = "stock_shares",
                        market = "shares",
                        primaryBoardId = "TQBR",
                        marketPriceBoardId = "TQBR",
                        effectiveBoardId = "TQBR",
                        addedAt = System.currentTimeMillis(),
                        lastResolvedAt = System.currentTimeMillis(),
                    )
                )

                val allStock3 = dao.getAllStocks()
                println("All stock3(should be 2 entry : $allStock3")

                val count = dao.getSecuritiesCount()
                println("sec count $count")

                val secbyisin = dao.getSecurityByIsin(ISIN_OFZ)
                println("sec by isin(ofz): $secbyisin")

                val secbyid = dao.getSecurityById(secbyisin.id)
                println("sec by id(ofz): $secbyid")

                val updated = secbyid.copy(fullName = "new full name")
                dao.updateSecurity(updated)

                val secbyisinUpdated = dao.getSecurityByIsin(ISIN_OFZ)
                println("sec after update(ofz): $secbyisinUpdated")

                val count1 = dao.getSecuritiesCount()
                println("sec count before delete $count1")

                dao.deleteSecurity(secbyisinUpdated)

                val count2 = dao.getSecuritiesCount()
                println("sec count after delete $count2")


            }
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