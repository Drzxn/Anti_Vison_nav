package com.visonnav.di

import com.visonnav.audio.AudioFeedbackManager
import com.visonnav.depth.DepthEstimator
import com.visonnav.hazard.HazardEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDepthEstimator(): DepthEstimator {
        return DepthEstimator()
    }

    @Provides
    @Singleton
    fun provideHazardEngine(): HazardEngine {
        return HazardEngine()
    }
    
    // AudioFeedbackManager and CameraManager have @Inject constructor so Hilt knows how to build them.
    // They are Singleton annotated.
}
