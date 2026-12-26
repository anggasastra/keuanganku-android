package com.anggasastra.keuanganku

import android.app.Application
import com.anggasastra.keuanganku.data.KeuangankuRepository
import com.anggasastra.keuanganku.data.SupabaseManager

class KeuangankuApp : Application() {
    lateinit var supabaseManager: SupabaseManager
        private set

    lateinit var repository: KeuangankuRepository
        private set

    override fun onCreate() {
        super.onCreate()
        supabaseManager = SupabaseManager(this)
        repository = KeuangankuRepository(this, supabaseManager)
    }
}
