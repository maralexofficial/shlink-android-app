package xyz.maralex.linkpilot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.Factory
import xyz.maralex.linkpilot.core.data.connection.DataStoreConnectionProfileRepository
import xyz.maralex.linkpilot.core.data.connection.RetrofitShlinkConnectionTester
import xyz.maralex.linkpilot.domain.connection.DeleteConnectionProfileUseCase
import xyz.maralex.linkpilot.domain.connection.GetConnectionProfilesUseCase
import xyz.maralex.linkpilot.domain.connection.SaveConnectionProfileUseCase
import xyz.maralex.linkpilot.domain.connection.SetActiveConnectionProfileUseCase
import xyz.maralex.linkpilot.domain.connection.TestConnectionUseCase
import xyz.maralex.linkpilot.ui.ConnectionProfilesViewModel
import xyz.maralex.linkpilot.ui.LinkPilotApp
import xyz.maralex.linkpilot.core.designsystem.LinkPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = DataStoreConnectionProfileRepository(applicationContext)
        val connectionTester = RetrofitShlinkConnectionTester()
        val viewModelFactory = object : Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (!modelClass.isAssignableFrom(ConnectionProfilesViewModel::class.java)) {
                    throw IllegalArgumentException("Unknown ViewModel class.")
                }
                return ConnectionProfilesViewModel(
                    getProfilesUseCase = GetConnectionProfilesUseCase(repository),
                    saveProfileUseCase = SaveConnectionProfileUseCase(repository),
                    deleteProfileUseCase = DeleteConnectionProfileUseCase(repository),
                    setActiveProfileUseCase = SetActiveConnectionProfileUseCase(repository),
                    testConnectionUseCase = TestConnectionUseCase(repository, connectionTester),
                ) as T
            }
        }
        val viewModel = ViewModelProvider(this, viewModelFactory)[ConnectionProfilesViewModel::class.java]
        setContent {
            LinkPilotTheme { LinkPilotApp(viewModel) }
        }
    }
}
