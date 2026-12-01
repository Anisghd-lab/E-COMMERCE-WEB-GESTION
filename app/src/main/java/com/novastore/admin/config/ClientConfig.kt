package com.novastore.admin.config

/**
 * ============================================================================
 * E-COMMERCE WEB-GESTION — CONFIGURATION CLIENT UNIQUE (PLUG & PLAY)
 * ============================================================================
 * Pour livrer l'application à un nouveau client, modifiez UNIQUEMENT ce fichier
 * avec les clés Supabase et Cloudflare R2 du client.
 */
object ClientConfig {
    const val DEFAULT_STORE_NAME = "NOVA_STORE"

    // 1. Supabase (Base de Données & Synchronisation Temps Réel)
    const val SUPABASE_URL = "https://hihqkfltbirmgueaiiby.supabase.co"
    const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImhpaHFrZmx0YmlybWd1ZWFpaWJ5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTU4ODQzNzMsImV4cCI6MjExMTQ2MDM3M30.q5Q3v07i4INLV7rsMempZzL485qKESLcjBss1rFz_l4"

    // 2. Cloudflare R2 (Stockage Médias 10 Go Gratuit via Worker sécurisé)
    const val R2_WORKER_URL = "https://e-commerce-website-r2.dili-express-notifications-dispatcher.workers.dev"
    const val R2_PUBLIC_URL = "https://pub-e7030705943746398d9ad29859efb92e.r2.dev"
    const val R2_UPLOAD_TOKEN = "r2_up_cac461e4d7b87092cbd421f79a5030e7d74d87dc96239bb8"
}
