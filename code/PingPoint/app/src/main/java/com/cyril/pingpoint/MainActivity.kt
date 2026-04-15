package com.cyril.pingpoint

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.cyril.pingpoint.notifications.NotificationRoutes
import com.cyril.pingpoint.ui.main.MainStartDestination
import com.cyril.pingpoint.ui.main.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    private lateinit var navController: NavController

    // Prevent repeated prompts when navigating around Home
    private var locationGateCheckedThisSession = false

    private val requestForegroundLocation = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        ensureLocationReady()
    }

    private val requestBackgroundLocation = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        ensureLocationReady()
    }

    private val requestPostNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // No-op for now. Notifications aren't required for location readiness.
    }

    private val openSettingsForResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        ensureLocationReady()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        // Fire location gate only when Home is visible
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.homeFragment -> {
                    if (!locationGateCheckedThisSession) {
                        locationGateCheckedThisSession = true
                        ensureLocationReady()
                    }
                }
                R.id.loginFragment, R.id.registerFragment -> {
                    // User is back in auth flow; next time they reach Home, gate should run again
                    locationGateCheckedThisSession = false
                }
            }
        }

        if (savedInstanceState == null) {
            viewModel.startDestination.observe(this) { dest ->
                val graph = navController.navInflater.inflate(R.navigation.nav_graph)
                graph.setStartDestination(
                    when (dest) {
                        MainStartDestination.Home -> R.id.homeFragment
                        MainStartDestination.Login -> R.id.loginFragment
                    }
                )
                navController.graph = graph
                handleNotificationIntent(intent)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.syncIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.action != NotificationRoutes.ACTION_OPEN_TASKS) return

        val placeId = intent.getStringExtra(NotificationRoutes.EXTRA_PLACE_ID).orEmpty()
        navigateToTasksForPlace(placeId)

        intent.action = null
        intent.removeExtra(NotificationRoutes.EXTRA_PLACE_ID)
    }

    private fun navigateToTasksForPlace(placeId: String) {
        val args = bundleOf("placeId" to placeId)

        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .build()

        navController.navigate(R.id.taskFragment, args, options)
    }

    private fun ensureLocationReady() {
        // 1) Foreground location permission
        if (!hasPostNotifications()) {
            requestPostNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (!hasForegroundLocation()) {
            requestForegroundLocation.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }

        // 2) Location services enabled (GPS or network)
        if (!isLocationEnabled()) {
            openSettingsForResult.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }

        // 3) Background permission for geofencing reliability (Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasBackgroundLocation()) {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                // Android 10: can request directly
                requestBackgroundLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                // Android 11+: typically user must enable "Allow all the time" in app settings
                openSettingsForResult.launch(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                    }
                )
            }
            return
        }

        // Ready: permissions granted + location enabled
        // Later: you can initialize geofences or location-dependent features here.
    }

    private fun hasForegroundLocation(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    private fun hasBackgroundLocation(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isLocationEnabled(): Boolean {
        val lm = getSystemService(LocationManager::class.java)
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}