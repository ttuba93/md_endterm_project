package com.example.myshelf

import android.content.Context
import com.example.myshelf.data.SettingsRepository
import com.example.myshelf.data.local.MyShelfDatabase
import com.example.myshelf.data.remote.AuthRemoteDataSource
import com.example.myshelf.data.remote.CloudDataSource
import com.example.myshelf.data.remote.OpenLibraryApi
import com.example.myshelf.data.repository.AuthRepository
import com.example.myshelf.data.repository.BookRepository
import com.example.myshelf.data.repository.CatalogRepository
import com.example.myshelf.data.repository.ProfileRepository
import com.example.myshelf.data.repository.ReadingSessionRepository
import com.example.myshelf.data.repository.SyncRepository
import com.example.myshelf.notifications.NotificationHelper
import com.example.myshelf.work.WorkScheduler
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AppContainer(context: Context) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val firebaseReady = FirebaseApp.getApps(context).isNotEmpty()
    private val database = MyShelfDatabase.build(context)

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder().header("User-Agent", "MyShelf/1.0 (student project)").build()
            )
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val api: OpenLibraryApi = Retrofit.Builder()
        .baseUrl("https://openlibrary.org/")
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(OpenLibraryApi::class.java)

    val settings = SettingsRepository(context)
    val notifier = NotificationHelper(context)
    val scheduler = WorkScheduler(context)

    private val authRemote = AuthRemoteDataSource(if (firebaseReady) FirebaseAuth.getInstance() else null)
    private val cloud = CloudDataSource(if (firebaseReady) FirebaseFirestore.getInstance() else null)

    val authRepository = AuthRepository(
        authRemote, cloud, database.profileDao(), database.bookDao(), scheduler, appScope
    )
    val catalogRepository = CatalogRepository(api, database.catalogDao())
    val bookRepository = BookRepository(
        database.bookDao(), database.sessionDao(), database.profileDao(), authRepository, scheduler, notifier
    )
    val sessionRepository = ReadingSessionRepository(
        database.sessionDao(), database.bookDao(), authRepository, scheduler, notifier
    )
    val profileRepository = ProfileRepository(cloud, database.profileDao(), authRepository)
    val syncRepository = SyncRepository(database.bookDao(), cloud, authRepository, settings)
}
