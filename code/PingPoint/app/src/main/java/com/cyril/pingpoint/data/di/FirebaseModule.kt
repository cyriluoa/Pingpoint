package com.cyril.pingpoint.data.di

import android.content.Context
import android.content.pm.PackageManager
import com.cyril.pingpoint.data.repo.AuthRepository
import com.cyril.pingpoint.data.repo.FirebaseAuthRepository
import com.cyril.pingpoint.data.repo.FirebaseGroupRepository
import com.cyril.pingpoint.data.repo.FirebaseHistoryRepository
import com.cyril.pingpoint.data.repo.FirebasePlaceRepository
import com.cyril.pingpoint.data.repo.FirebaseUserRepository
import com.cyril.pingpoint.data.repo.FirebaseVisitRepository
import com.cyril.pingpoint.data.repo.GooglePlacesSearchRepository
import com.cyril.pingpoint.data.repo.GroupRepository
import com.cyril.pingpoint.data.repo.HistoryRepository
import com.cyril.pingpoint.data.repo.PlaceRepository
import com.cyril.pingpoint.data.repo.PlacesSearchRepository
import com.cyril.pingpoint.data.repo.UserRepository
import com.cyril.pingpoint.data.repo.VisitRepository
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun providePlacesClient(@ApplicationContext context: Context): PlacesClient {
        // Read the same key you already use for Maps from manifest meta-data
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        val apiKey = appInfo.metaData.getString("com.google.android.geo.API_KEY")
            ?: throw IllegalStateException("Missing com.google.android.geo.API_KEY in AndroidManifest.xml")

        if (!Places.isInitialized()) {
            Places.initialize(context, apiKey)
        }
        return Places.createClient(context)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepoModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: FirebaseAuthRepository
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        impl: FirebaseUserRepository
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindPlaceRepository(
        impl: FirebasePlaceRepository
    ): PlaceRepository

    @Binds
    @Singleton
    abstract fun bindPlacesSearchRepository(
        impl: GooglePlacesSearchRepository
    ): PlacesSearchRepository

    @Binds
    abstract fun bindHistoryRepository(
        impl: FirebaseHistoryRepository
    ): HistoryRepository

    @Binds
    @Singleton
    abstract fun bindGroupRepository(
        impl: FirebaseGroupRepository
    ): GroupRepository

    @Binds
    @Singleton
    abstract fun bindVisitRepository(
        impl: FirebaseVisitRepository
    ): VisitRepository
}
