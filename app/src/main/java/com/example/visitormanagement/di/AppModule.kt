package com.example.visitormanagement.di

import android.content.Context
import androidx.room.Room
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.visitormanagement.data.local.VisitorDatabase
import com.example.visitormanagement.data.remote.VisitorApi
import com.example.visitormanagement.data.repository.VisitorRepositoryImpl
import com.example.visitormanagement.data.repository.TieredVisitorRepository
import com.example.visitormanagement.domain.repository.VisitorRepository
import com.example.visitormanagement.util.ExcelArchiver
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VisitorDatabase {
        return Room.databaseBuilder(
            context,
            VisitorDatabase::class.java,
            "visitor_db"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    @Singleton
    fun provideVisitorDao(database: VisitorDatabase) = database.visitorDao()

    @Provides
    @Singleton
    fun provideDestinationDao(database: VisitorDatabase) = database.destinationDao()

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): android.content.SharedPreferences {
        return context.getSharedPreferences("visitor_management_prefs", Context.MODE_PRIVATE)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(@ApplicationContext context: Context): OkHttpClient {
        val encryptedPrefs = EncryptedSharedPreferences.create(
            context,
            "secure_prefs",
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        return OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = encryptedPrefs.getString("auth_token", null)
                val request = chain.request().newBuilder()
                if (token != null) {
                    request.addHeader("Authorization", "Bearer $token")
                }
                chain.proceed(request.build())
            }
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideVisitorApi(okHttpClient: OkHttpClient): VisitorApi {
        return Retrofit.Builder()
            .baseUrl("https://your-api-url.com/") // Replace with actual URL
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(VisitorApi::class.java)
    }

    @Provides
    @Singleton
    fun provideVisitorRepository(
        visitorDao: com.example.visitormanagement.data.local.dao.VisitorDao,
        destinationDao: com.example.visitormanagement.data.local.dao.DestinationDao,
        api: VisitorApi,
        gson: Gson
    ): VisitorRepository {
        return VisitorRepositoryImpl(visitorDao, destinationDao, api, gson)
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return Firebase.firestore
    }

    @Provides
    @Singleton
    fun provideFirebaseStorage(): FirebaseStorage {
        return Firebase.storage
    }

    @Provides
    @Singleton
    fun provideExcelArchiver(@ApplicationContext context: Context): ExcelArchiver {
        return ExcelArchiver(context)
    }

    @Provides
    @Singleton
    fun provideTieredVisitorRepository(
        visitorDao: com.example.visitormanagement.data.local.dao.VisitorDao,
        destinationDao: com.example.visitormanagement.data.local.dao.DestinationDao,
        firestore: FirebaseFirestore,
        storage: FirebaseStorage,
        excelArchiver: ExcelArchiver,
        @ApplicationContext context: Context
    ): TieredVisitorRepository {
        return TieredVisitorRepository(
            visitorDao,
            destinationDao,
            firestore,
            storage,
            excelArchiver,
            context
        )
    }
}
