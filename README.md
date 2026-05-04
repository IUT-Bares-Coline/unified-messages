# 📬 Messages Unifiés — Application Android

Application Android qui centralise vos SMS, WhatsApp, Messenger et Instagram en un seul endroit.

---

## 🔧 Installation

### Prérequis
- Android Studio (Hedgehog ou plus récent)
- Android SDK 26+ (Android 8.0)
- Un téléphone Android ou émulateur

### Étapes
1. Ouvrez Android Studio → **Open an Existing Project**
2. Sélectionnez le dossier `UnifiedMessages`
3. Attendez que Gradle synchronise les dépendances
4. Branchez votre téléphone (activez le mode développeur + débogage USB)
5. Appuyez sur **Run ▶️**

---

## 📋 Fonctionnalités

| Source | Lecture | Réponse directe |
|--------|---------|-----------------|
| 📱 SMS | ✅ Historique complet | ✅ Envoi natif |
| 💚 WhatsApp | ✅ Notifications temps réel | ✅ Ouvre WA avec texte pré-rempli |
| 💙 Messenger | ✅ Notifications temps réel | ↗️ Ouvre Messenger |
| 💗 Instagram | ✅ Notifications temps réel | ↗️ Ouvre Instagram |

---

## 🔑 Permissions requises

### Au premier lancement
L'app vous demandera :
1. **READ/SEND SMS** — pour lire et envoyer des SMS
2. **READ_CONTACTS** — pour afficher les noms au lieu des numéros

### Configuration manuelle (une seule fois)
Pour recevoir WhatsApp/Messenger/Instagram :
1. Ouvrez **Paramètres** → **Applications** → **Accès spéciaux** → **Accès aux notifications**
2. Activez **Messages Unifiés**

Ou appuyez sur le bouton ⚙️ en bas à droite dans l'app.

---

## ⚠️ Limites techniques

- **Messenger & Instagram** : Réponse impossible directement (politique Meta). L'app ouvre l'application concernée d'un tap.
- **WhatsApp** : Réponse via deep link `wa.me/` — ouvre WhatsApp avec le texte pré-rempli prêt à envoyer.
- **Historique** : Seuls les messages reçus APRÈS l'activation de l'accès aux notifications sont capturés pour WA/Insta/Messenger. Les SMS ont un historique complet.
- **Android 13+** : Permission supplémentaire `POST_NOTIFICATIONS` requise.

---

## 🏗️ Architecture

```
com.unified.messages/
├── model/
│   ├── Message.kt          — Modèle de données (Message, Conversation, MessageSource)
│   └── MessageRepository.kt — Store central (Singleton)
├── service/
│   ├── NotificationService.kt — Lit les notifications WA/FB/IG
│   ├── SmsReceiver.kt         — Reçoit les SMS entrants
│   └── SmsSender.kt           — Envoie les SMS
├── adapter/
│   ├── ConversationAdapter.kt — Liste des conversations
│   └── MessageAdapter.kt      — Bulles de messages
└── ui/
    ├── MainActivity.kt         — Écran principal (liste conversations)
    └── ConversationActivity.kt — Écran de conversation
```

---

## 🔄 Évolutions possibles

- [ ] Persistance locale (Room Database) pour conserver l'historique hors-ligne
- [ ] Recherche dans les messages
- [ ] Filtrer par source (SMS / WhatsApp / etc.)
- [ ] Notifications push quand un message arrive
- [ ] Thème sombre
