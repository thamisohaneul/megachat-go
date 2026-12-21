package com.example.data

/**
 * Ensures every field in [LocalizedUiStrings] gracefully falls back to English
 * if any individual string is blank or missing.
 */
fun LocalizedUiStrings.withEnglishFallback(): LocalizedUiStrings {
    val en = AppLanguage.ENGLISH_STRINGS
    return LocalizedUiStrings(
        settingsTitle = settingsTitle.ifBlank { en.settingsTitle },
        appLanguageTitle = appLanguageTitle.ifBlank { en.appLanguageTitle },
        accountTitle = accountTitle.ifBlank { en.accountTitle },
        privacyTitle = privacyTitle.ifBlank { en.privacyTitle },
        chatsTitle = chatsTitle.ifBlank { en.chatsTitle },
        notificationsTitle = notificationsTitle.ifBlank { en.notificationsTitle },
        storageTitle = storageTitle.ifBlank { en.storageTitle },
        helpTitle = helpTitle.ifBlank { en.helpTitle },
        inviteFriendTitle = inviteFriendTitle.ifBlank { en.inviteFriendTitle },
        logoutTitle = logoutTitle.ifBlank { en.logoutTitle },
        accountSubtitle = accountSubtitle.ifBlank { en.accountSubtitle },
        privacySubtitle = privacySubtitle.ifBlank { en.privacySubtitle },
        chatsSubtitle = chatsSubtitle.ifBlank { en.chatsSubtitle },
        notificationsSubtitle = notificationsSubtitle.ifBlank { en.notificationsSubtitle },
        storageSubtitle = storageSubtitle.ifBlank { en.storageSubtitle },
        helpSubtitle = helpSubtitle.ifBlank { en.helpSubtitle },
        inviteSubtitle = inviteSubtitle.ifBlank { en.inviteSubtitle },
        logoutSubtitle = logoutSubtitle.ifBlank { en.logoutSubtitle },
        logoutConfirmMessage = logoutConfirmMessage.ifBlank { en.logoutConfirmMessage },
        updatesTab = updatesTab.ifBlank { en.updatesTab },
        channelsTab = channelsTab.ifBlank { en.channelsTab },
        peepsTab = peepsTab.ifBlank { en.peepsTab },
        chatsTab = chatsTab.ifBlank { en.chatsTab },
        profileTab = profileTab.ifBlank { en.profileTab },
        searchPlaceholder = searchPlaceholder.ifBlank { en.searchPlaceholder },
        searchLanguagePlaceholder = searchLanguagePlaceholder.ifBlank { en.searchLanguagePlaceholder },
        searchChatsPlaceholder = searchChatsPlaceholder.ifBlank { en.searchChatsPlaceholder },
        searchWavesPlaceholder = searchWavesPlaceholder.ifBlank { en.searchWavesPlaceholder },
        searchPeepsPlaceholder = searchPeepsPlaceholder.ifBlank { en.searchPeepsPlaceholder },
        searchPostsPlaceholder = searchPostsPlaceholder.ifBlank { en.searchPostsPlaceholder },
        selectedBadgeText = selectedBadgeText.ifBlank { en.selectedBadgeText },
        saveLabel = saveLabel.ifBlank { en.saveLabel },
        saveChangesLabel = saveChangesLabel.ifBlank { en.saveChangesLabel },
        deleteLabel = deleteLabel.ifBlank { en.deleteLabel },
        sendLabel = sendLabel.ifBlank { en.sendLabel },
        cancelLabel = cancelLabel.ifBlank { en.cancelLabel },
        editLabel = editLabel.ifBlank { en.editLabel },
        shareLabel = shareLabel.ifBlank { en.shareLabel },
        copyTextLabel = copyTextLabel.ifBlank { en.copyTextLabel },
        copyLinkLabel = copyLinkLabel.ifBlank { en.copyLinkLabel },
        followLabel = followLabel.ifBlank { en.followLabel },
        followingLabel = followingLabel.ifBlank { en.followingLabel },
        messageLabel = messageLabel.ifBlank { en.messageLabel },
        addStoryLabel = addStoryLabel.ifBlank { en.addStoryLabel },
        createPostLabel = createPostLabel.ifBlank { en.createPostLabel },
        repostLabel = repostLabel.ifBlank { en.repostLabel },
        removeRepostLabel = removeRepostLabel.ifBlank { en.removeRepostLabel },
        addToStoryLabel = addToStoryLabel.ifBlank { en.addToStoryLabel },
        deletePostLabel = deletePostLabel.ifBlank { en.deletePostLabel },
        noPostsYetLabel = noPostsYetLabel.ifBlank { en.noPostsYetLabel },
        refreshForMorePostsLabel = refreshForMorePostsLabel.ifBlank { en.refreshForMorePostsLabel },
        feedShuffledLabel = feedShuffledLabel.ifBlank { en.feedShuffledLabel },
        commentsLabel = commentsLabel.ifBlank { en.commentsLabel },
        likesLabel = likesLabel.ifBlank { en.likesLabel },
        addCommentPlaceholder = addCommentPlaceholder.ifBlank { en.addCommentPlaceholder },
        typeMessagePlaceholder = typeMessagePlaceholder.ifBlank { en.typeMessagePlaceholder },
        replyPlaceholder = replyPlaceholder.ifBlank { en.replyPlaceholder },
        viewsLabel = viewsLabel.ifBlank { en.viewsLabel },
        allLabel = allLabel.ifBlank { en.allLabel },
        unreadLabel = unreadLabel.ifBlank { en.unreadLabel },
        groupsLabel = groupsLabel.ifBlank { en.groupsLabel },
        requestsLabel = requestsLabel.ifBlank { en.requestsLabel },
        editProfileLabel = editProfileLabel.ifBlank { en.editProfileLabel },
        startNewChatLabel = startNewChatLabel.ifBlank { en.startNewChatLabel },
        markAllReadLabel = markAllReadLabel.ifBlank { en.markAllReadLabel },
        newWaveLabel = newWaveLabel.ifBlank { en.newWaveLabel },
        languageChangedTemplate = languageChangedTemplate.ifBlank { en.languageChangedTemplate }
    )
}

internal data class SettingsSubtitlesOverride(
    val accountSubtitle: String,
    val privacySubtitle: String,
    val chatsSubtitle: String,
    val notificationsSubtitle: String,
    val storageSubtitle: String,
    val helpSubtitle: String,
    val inviteSubtitle: String,
    val logoutSubtitle: String,
    val logoutConfirmMessage: String
)

object LocalizedStringsCatalog {

    private val subtitleOverrides: Map<String, SettingsSubtitlesOverride> = mapOf(
        "pt" to SettingsSubtitlesOverride(
            accountSubtitle = "Chaves de acesso, E-mail, Segurança, Excluir conta",
            privacySubtitle = "Modo Fantasma, bloqueio de conversa, foto, status, grupos",
            chatsSubtitle = "Tema, papel de parede, visibilidade de mídia, fonte",
            notificationsSubtitle = "Mensagens, Chamadas, Ao vivo, Curtidas, Comentários",
            storageSubtitle = "Economia de dados, Uso de rede, Limpeza, Qualidade",
            helpSubtitle = "Central de ajuda, Enviar feedback, Termos, Privacidade",
            inviteSubtitle = "Compartilhar link e convidar via Contatos",
            logoutSubtitle = "Alternar ou gerenciar contas conectadas",
            logoutConfirmMessage = "Tem certeza de que deseja sair do MegaChat"
        ),
        "ar" to SettingsSubtitlesOverride(
            accountSubtitle = "مفاتيح المرور، البريد الإلكتروني، الأمان، حذف الحساب",
            privacySubtitle = "وضع الشبح، قفل الدردشة، صورة الملف، القصة، المجموعات",
            chatsSubtitle = "المظهر، خلفية الدردشة، ظهور الوسائط، حجم الخط",
            notificationsSubtitle = "الرسائل، المكالمات، البث المباشر، الإعجابات، التعليقات",
            storageSubtitle = "توفير البيانات، استخدام الشبكة، التنظيف، جودة الوسائط",
            helpSubtitle = "مركز المساعدة، إرسال ملاحظات، الشروط، سياسة الخصوصية",
            inviteSubtitle = "مشاركة الرابط والدعوة عبر جهات الاتصال",
            logoutSubtitle = "تبديل أو إدارة الحسابات المسجلة",
            logoutConfirmMessage = "هل أنت متأكد أنك تريد تسجيل الخروج من MegaChat"
        ),
        "hi" to SettingsSubtitlesOverride(
            accountSubtitle = "पासकी, ईमेल, सुरक्षा, खाता हटाएं",
            privacySubtitle = "घोस्ट मोड, चैट लॉक, प्रोफ़ाइल फ़ोटो, स्टोरी, समूह",
            chatsSubtitle = "थीम मोड, चैट थीम, मीडिया दृश्यता, फ़ॉन्ट आकार",
            notificationsSubtitle = "संदेश, कॉल, लाइव, पसंद, टिप्पणियां, फ़ॉलो, रीपोस्ट",
            storageSubtitle = "डेटा सेवर, नेटवर्क उपयोग, क्लीनअप, मीडिया गुणवत्ता",
            helpSubtitle = "सहायता केंद्र, फ़ीडबैक भेजें, सेवा की शर्तें, गोपनीयता",
            inviteSubtitle = "लिंक साझा करें और संपर्कों से आमंत्रित करें",
            logoutSubtitle = "लॉग-इन किए गए खातों को बदलें या प्रबंधित करें",
            logoutConfirmMessage = "क्या आप वाकई MegaChat से लॉग आउट करना चाहते हैं"
        ),
        "ru" to SettingsSubtitlesOverride(
            accountSubtitle = "Ключи доступа, Эл. почта, Безопасность, Удалить аккаунт",
            privacySubtitle = "Режим невидимки, блокировка чата, фото, истории, группы",
            chatsSubtitle = "Тема оформления, фон чата, видимость медиа, размер шрифта",
            notificationsSubtitle = "Сообщения, Звонки, Эфир, Лайки, Комментарии, Подписки",
            storageSubtitle = "Экономия трафика, Сеть, Очистка, Качество медиа",
            helpSubtitle = "Справка, Отправить отзыв, Условия, Конфиденциальность",
            inviteSubtitle = "Поделиться ссылкой и пригласить из контактов",
            logoutSubtitle = "Переключение и управление аккаунтами",
            logoutConfirmMessage = "Вы действительно хотите выйти из MegaChat"
        ),
        "ja" to SettingsSubtitlesOverride(
            accountSubtitle = "パスキー、メール、セキュリティ、アカウント削除",
            privacySubtitle = "ゴーストモード、チャットロック、プロフィール写真、グループ",
            chatsSubtitle = "テーマ、チャット背景、メディア表示、文字サイズ",
            notificationsSubtitle = "メッセージ、通話、ライブ、いいね、コメント、フォロー",
            storageSubtitle = "データ節約、ネットワーク使用量、クリーンアップ、画質",
            helpSubtitle = "ヘルプセンター、フィードバック、利用規約、プライバシー",
            inviteSubtitle = "リンクを共有して連絡先から招待",
            logoutSubtitle = "ログイン中のアカウントを切り替え・管理",
            logoutConfirmMessage = "MegaChat からログアウトしてもよろしいですか"
        ),
        "ko" to SettingsSubtitlesOverride(
            accountSubtitle = "패스키, 이메일, 보안, 계정 삭제",
            privacySubtitle = "고스트 모드, 채팅 잠금, 프로필 사진, 스토리, 그룹",
            chatsSubtitle = "테마 모드, 채팅 배경, 미디어 표시, 글자 크기",
            notificationsSubtitle = "메시지, 통화, 라이브, 좋아요, 댓글, 팔로우, 리포스트",
            storageSubtitle = "데이터 절약, 네트워크 사용량, 정리 마법사, 미디어 품질",
            helpSubtitle = "고객센터, 의견 보내기, 이용약관, 개인정보 처리방침",
            inviteSubtitle = "링크 공유 및 연락처로 초대",
            logoutSubtitle = "로그인된 계정 전환 또는 관리",
            logoutConfirmMessage = "MegaChat에서 로그아웃하시겠습니까"
        ),
        "it" to SettingsSubtitlesOverride(
            accountSubtitle = "Passkey, Email, Sicurezza, Elimina account",
            privacySubtitle = "Modalità fantasma, blocco chat, foto profilo, storie, gruppi",
            chatsSubtitle = "Tema, sfondo chat, visibilità media, dimensione carattere",
            notificationsSubtitle = "Messaggi, Chiamate, Live, Mi piace, Commenti, Follower",
            storageSubtitle = "Risparmio dati, Uso rete, Pulizia, Qualità media",
            helpSubtitle = "Centro assistenza, Invia feedback, Termini, Privacy",
            inviteSubtitle = "Condividi link e invita dai Contatti",
            logoutSubtitle = "Cambia o gestisci gli account connessi",
            logoutConfirmMessage = "Sei sicuro di voler uscire da MegaChat"
        ),
        "sw" to SettingsSubtitlesOverride(
            accountSubtitle = "Funguo za siri, Barua pepe, Usalama, Futa akaunti",
            privacySubtitle = "Hali ya siri, kufunga soga, picha, hadithi, vikundi",
            chatsSubtitle = "Mandhari, mandharinyuma ya soga, picha na video, ukubwa wa maandishi",
            notificationsSubtitle = "Ujumbe, Simu, Mubashara, Vipendwa, Maoni, Wafuasi",
            storageSubtitle = "Kuokoa data, Matumizi ya mtandao, Usafishaji, Ubora wa media",
            helpSubtitle = "Kituo cha msaada, Tuma maoni, Masharti, Faragha",
            inviteSubtitle = "Shiriki kiungo na alika kupitia Anwani",
            logoutSubtitle = "Badili au dhibiti akaunti zilizoingia",
            logoutConfirmMessage = "Una uhakika unataka kuondoka kwenye MegaChat"
        ),
        "af" to SettingsSubtitlesOverride(
            accountSubtitle = "Wagwoordsleutels, E-pos, Sekuriteit, Skrap rekening",
            privacySubtitle = "Spookmodus, kletsslot, profielfoto, storie, groepe",
            chatsSubtitle = "Tema-modus, klets-tema, mediasigbaarheid, lettergrootte",
            notificationsSubtitle = "Boodskappe, Oproepe, Regstreeks, Hou van, Kommentaar",
            storageSubtitle = "Databesparer, Netwerkgebruik, Opruiming, Mediakwaliteit",
            helpSubtitle = "Hulpsentrum, Stuur terugvoer, Diensbepalings, Privaatheid",
            inviteSubtitle = "Deel skakel en nooi via Kontakte",
            logoutSubtitle = "Wissel of bestuur aangemelde rekeninge",
            logoutConfirmMessage = "Is jy seker jy wil by MegaChat uitteken"
        ),
        "zu" to SettingsSubtitlesOverride(
            accountSubtitle = "Izihluthulelo, I-imeyili, Ukuphepha, Susa i-akhawunti",
            privacySubtitle = "Indlela eyimfihlo, ukhiye wengxoxo, isithombe, indaba, amaqembu",
            chatsSubtitle = "Itimu, ingemuva lengxoxo, ukubonakala kwemidiya, usayizi",
            notificationsSubtitle = "Imilayezo, Izingcingo, Bukhoma, Ukuthanda, Amazwana",
            storageSubtitle = "Ukonga idatha, Ukusetshenziswa kwenethiwekhi, Ukuhlanza",
            helpSubtitle = "Isikhungo sosizo, Thumela impendulo, Imigomo, Ubumfihlo",
            inviteSubtitle = "Yabelana ngesixhumanisi futhi umeme ngezinombolo",
            logoutSubtitle = "Shintsha noma phatha ama-akhawunti angenile",
            logoutConfirmMessage = "Uqinisekile ukuthi ufuna ukuphuma ku-MegaChat"
        )
    )

    private val allCatalogEntries: Map<String, LocalizedUiStrings> by lazy {
        LocalizedStringsGroupA.entries + LocalizedStringsGroupB.entries
    }

    fun resolveForLanguage(code: String, baseStrings: LocalizedUiStrings?): LocalizedUiStrings {
        val normalized = code.trim()
        val resolvedBase = baseStrings ?: allCatalogEntries[normalized] ?: AppLanguage.ENGLISH_STRINGS
        val sub = subtitleOverrides[normalized]
        val merged = if (sub != null) {
            resolvedBase.copy(
                accountSubtitle = sub.accountSubtitle,
                privacySubtitle = sub.privacySubtitle,
                chatsSubtitle = sub.chatsSubtitle,
                notificationsSubtitle = sub.notificationsSubtitle,
                storageSubtitle = sub.storageSubtitle,
                helpSubtitle = sub.helpSubtitle,
                inviteSubtitle = sub.inviteSubtitle,
                logoutSubtitle = sub.logoutSubtitle,
                logoutConfirmMessage = sub.logoutConfirmMessage
            )
        } else {
            resolvedBase
        }
        return merged.withEnglishFallback()
    }
}
