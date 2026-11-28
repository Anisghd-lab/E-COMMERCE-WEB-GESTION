# 📱 E-COMMERCE WEB-GESTION — Application Android Dashboard

Application Android professionnelle (Kotlin + Jetpack Compose) connectée en temps réel à **Supabase** pour administrer une boutique e-commerce moderne multi-catégories avec gestion des stocks, des prix et validation des commandes.

---

## ⚡ Fonctionnalités Clés

1. **📦 Gestion des Stocks & Prix en Direct (Blink Web Sync)** :
   - Mise à jour instantanée des stocks disponibles (`stock_quantity`) et des prix de vente (`price_da`).
   - Chaque modification diffuse un événement WebSocket Supabase Realtime qui déclenche une animation visuelle d'impulsion néon (`.blink-update`) sur la boutique web en direct pour les clients connectés.

2. **🚚 Gestion des Commandes Cash On Delivery (69 Wilayas Algérie)** :
   - Réception et filtrage des commandes (`Toutes`, `En attente`, `Confirmées`, `Appel Requis`).
   - Détails complets : Nom, Prénom, Téléphone (format algérien), Wilaya de destination (parmi les 69 Wilayas), adresse et articles commandés.
   - Transition des statuts de commande : `pending` ➔ `confirmed` ➔ `shipped` ➔ `delivered`.

3. **🤖 Agent de Confirmation WhatsApp & Repli Appel Téléphonique** :
   - Génération de message de confirmation personnalisé avec récapitulatif complet de la commande et demande de validation expresse 24h-48h.
   - Détection automatique de l'installation de WhatsApp sur le terminal (`com.whatsapp` / `com.whatsapp.w4b`).
   - **Mode Fallback Appel Requis** : Si le client ne possède pas WhatsApp ou est injoignable, l'agent déclenche automatiquement l'alerte rouge `⚠️ APPEL REQUIS : Le client n'a pas WhatsApp !`, enregistre la mention dans Supabase (`call_required = true`, `whatsapp_status = 'no_whatsapp'`) et active un bouton d'appel direct 1-tap (`Intent.ACTION_DIAL`).

---

## 🛠️ Stack Technique

- **Langage** : Kotlin 2.0 / Jetpack Compose Material 3
- **Réseau & API** : OkHttp 4.12, Kotlinx Coroutines, Kotlinx Serialization
- **Base de Données & Temps Réel** : Supabase PostgreSQL (`products`, `orders`)
- **Compilation CI/CD** : GitHub Actions Workflow (`.github/workflows/build-apk.yml`)
- **Signature APK** : Keystore debug automatique pour déploiement immédiat

---

## 🚀 Téléchargement de l'APK

Téléchargez la dernière version compilée directement depuis l'onglet [Releases](https://github.com/Anisghd-lab/E-COMMERCE-WEB-GESTION/releases).
