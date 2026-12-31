// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026 DFD (dfdx047)

package com.dfdx047.dragonblast

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.dfdx047.dragonblast.data.GameTitle
import com.dfdx047.dragonblast.ui.LauncherApp
import com.dfdx047.dragonblast.ui.LauncherViewModel
import com.dfdx047.dragonblast.ui.theme.DragonBlastTheme

class LauncherActivity : AppCompatActivity() {
    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            intent.getStringExtra("game")?.let { vm.selectGame(GameTitle.fromId(it)) }
            if (intent.getBooleanExtra("play", false)) {
                vm.selectGame(GameTitle.active(this))
                vm.play(this)
            }
        }
        setContent {
            DragonBlastTheme {
                LauncherApp(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }
}
