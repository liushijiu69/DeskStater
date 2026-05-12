package com.liushijiu.ui


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import com.liushijiu.manager.AppKeys
import com.liushijiu.manager.StateManager
import com.liushijiu.task.impl.task1

import mu.KotlinLogging
private val logger = KotlinLogging.logger {}

@Composable
@Preview
fun App() {
    var showContent by StateManager.observe(AppKeys.showContent) { true }
    val count by StateManager.observe(AppKeys.count) { 0 }

    MaterialTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            Button(onClick = { if (count == 0) showContent = !showContent ; task1() }) {
                if (showContent) Text("快来点击")
                else Text("点击次数:$count")
            }

        }
    }
}
