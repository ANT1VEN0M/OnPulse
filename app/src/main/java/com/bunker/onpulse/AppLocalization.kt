package com.bunker.onpulse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "ru" }

private val english = mapOf(
    "Разрешить работу в фоне?" to "Allow background activity?",
    "Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора." to "Android may restrict OnPulse in the background or when the screen is locked. Allow unrestricted battery use to help keep the VPN connected. This may slightly increase battery usage.",
    "НАСТРОИТЬ" to "SET UP", "ПОЗЖЕ" to "LATER",
    "СЕРВЕР ВЫХОДА" to "EXIT SERVER", "АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА" to "AUTO-SELECT BEST SERVER",
    "ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ" to "SECURE TUNNEL ACTIVE",
    "СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ" to "COPY DIAGNOSTIC LOGS",
    "Измерение через активный VPN-туннель" to "Test through the active VPN tunnel",
    "Сначала подключи VPN — иначе измерение будет не через туннель." to "Connect to the VPN first so the test runs through the tunnel.",
    "Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно." to "The test uses real HTTP downloads and uploads. Results are not simulated.",
    "Удалить подписку?" to "Delete subscription?", "УДАЛИТЬ" to "DELETE", "ОТМЕНА" to "CANCEL",
    "СЕРВЕРЫ" to "SERVERS", "Поиск сервера" to "Search servers",
    "Название, страна, адрес, протокол" to "Name, country, address, protocol",
    "ПРОВЕРИТЬ СЕРВЕРЫ" to "CHECK SERVERS", "ПУСК · ВЫБРАННЫЙ СЕРВЕР" to "CONNECT · SELECTED SERVER",
    "Выбери сервер, который прошёл проверку, чтобы запустить его вручную." to "Select a server that passed the check to connect manually.",
    "Подписок пока нет." to "No subscriptions yet.", "ОБН." to "REFRESH",
    "Название группы" to "Group name", "Например, Основная" to "For example, Main",
    "Ссылка на подписку" to "Subscription URL", "ОБНОВИТЬ" to "UPDATE",
    "Пока нет серверов" to "No servers yet.",
    "Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве." to "Import a file with server links or a Base64 subscription. Servers are saved on this device.",
    "ИМПОРТ КОНФИГУРАЦИЙ" to "IMPORT CONFIGURATIONS",
    "По этому фильтру серверов нет. Измени поиск или выбери «Все». " to "No servers match this filter. Change the search or select All.",
    "ЕЩЁ НЕ ПРОВЕРЕН" to "NOT CHECKED YET", "ДОБАВИТЬ КОНФИГУРАЦИИ" to "ADD CONFIGURATIONS",
    "СЕРВИСЫ ПРОВЕРКИ" to "CHECK SERVICES",
    "Отметь сайты, которые должны открываться через VPN. Сервер пройдёт проверку, только если ответили все выбранные сервисы." to "Select the websites that must be reachable through the VPN. A server passes only if every selected service responds.",
    "ВЫБРАТЬ ВСЁ" to "SELECT ALL", "БАЗОВЫЕ" to "ESSENTIAL",
    "МАГАЗИНЫ" to "SHOPPING", "СОЦСЕТИ" to "SOCIAL",
    "ВИДЕО / МУЗЫКА" to "VIDEO / MUSIC", "ОТКЛЮЧИТЬ ВСЁ" to "DISABLE ALL",
    "ДОБАВИТЬ СВОЙ САЙТ" to "ADD CUSTOM WEBSITE", "Название" to "Name",
    "Например, мой сервис" to "For example, my service", "HTTPS-адрес" to "HTTPS address",
    "ДОБАВИТЬ СЕРВИС" to "ADD SERVICE",
    "Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает." to "The check sends an HTTP GET request through the tested server. HTTP 2xx–4xx responses count as reachable: a site may return 403 due to its protection while the connection still works.",
    "МАРШРУТИЗАЦИЯ" to "ROUTING", "Какие приложения направлять через VPN." to "Choose which apps use the VPN.",
    "Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении." to "Choose which apps use the VPN. Changes apply on the next connection.",
    "Найти приложение" to "Find an app", "АДРЕС ПРОВЕРКИ ПИНГА" to "PING CHECK ADDRESS",
    "Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки." to "This HTTPS address is checked through each server and is used to calculate latency.",
    "СОХРАНИТЬ" to "SAVE", "СБРОСИТЬ" to "RESET", "ОФОРМЛЕНИЕ" to "APPEARANCE",
    "Выбери цвет интерфейса" to "Choose interface color", "СВОЙ ЦВЕТ АКЦЕНТА" to "CUSTOM ACCENT COLOR",
    "Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок." to "Enter any HEX color to change buttons, indicators and highlights.",
    "ФОНОВОЕ ИЗОБРАЖЕНИЕ" to "BACKGROUND IMAGE", "СБРОСИТЬ ФОН" to "RESET BACKGROUND",
    "Готовые темы можно оставить как основу и менять цвет акцента отдельно." to "Keep a preset theme and customize its accent color separately.",
    "ЯЗЫК ПРИЛОЖЕНИЯ" to "APP LANGUAGE", "Системный язык" to "System language",
    "Главная" to "Home", "Серверы" to "Servers", "Маршрут" to "Routing", "Спидтест" to "Speed test", "Настройки" to "Settings", "ПРОВЕРЕНО СЕРВЕРОВ" to "SERVERS CHECKED"
)

private val german = mapOf(
    "Разрешить работу в фоне?" to "Hintergrundaktivität erlauben?",
    "Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора." to "Android kann OnPulse im Hintergrund oder bei gesperrtem Bildschirm einschränken. Erlaube uneingeschränkte Akkunutzung, damit die VPN-Verbindung bestehen bleibt. Dadurch kann der Akkuverbrauch leicht steigen.",
    "НАСТРОИТЬ" to "EINSTELLEN", "ПОЗЖЕ" to "SPÄTER",
    "СЕРВЕР ВЫХОДА" to "AUSGANGSSERVER", "АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА" to "BESTEN SERVER AUTOMATISCH WÄHLEN",
    "ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ" to "SICHERER TUNNEL AKTIV",
    "СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ" to "DIAGNOSEPROTOKOLLE KOPIEREN",
    "Измерение через активный VPN-туннель" to "Test über den aktiven VPN-Tunnel",
    "Сначала подключи VPN — иначе измерение будет не через туннель." to "Verbinde zuerst das VPN, damit der Test über den Tunnel läuft.",
    "Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно." to "Der Test verwendet echte HTTP-Downloads und -Uploads. Die Ergebnisse sind nicht simuliert.",
    "Удалить подписку?" to "Abonnement löschen?", "УДАЛИТЬ" to "LÖSCHEN", "ОТМЕНА" to "ABBRECHEN",
    "СЕРВЕРЫ" to "SERVER", "Поиск сервера" to "Server suchen",
    "Название, страна, адрес, протокол" to "Name, Land, Adresse, Protokoll",
    "ПРОВЕРИТЬ СЕРВЕРЫ" to "SERVER PRÜFEN", "ПУСК · ВЫБРАННЫЙ СЕРВЕР" to "VERBINDEN · AUSGEWÄHLTER SERVER",
    "Выбери сервер, который прошёл проверку, чтобы запустить его вручную." to "Wähle einen erfolgreichen Server, um ihn manuell zu verbinden.",
    "Подписок пока нет." to "Noch keine Abonnements.", "ОБН." to "AKTUAL.",
    "Название группы" to "Gruppenname", "Например, Основная" to "Zum Beispiel: Haupt",
    "Ссылка на подписку" to "Abonnement-URL", "ОБНОВИТЬ" to "AKTUALISIEREN",
    "Пока нет серверов" to "Noch keine Server.",
    "Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве." to "Importiere eine Datei mit Serverlinks oder ein Base64-Abonnement. Die Server werden auf diesem Gerät gespeichert.",
    "ИМПОРТ КОНФИГУРАЦИЙ" to "KONFIGURATIONEN IMPORTIEREN",
    "По этому фильтру серверов нет. Измени поиск или выбери «Все». " to "Keine Server für diesen Filter. Ändere die Suche oder wähle Alle.",
    "ЕЩЁ НЕ ПРОВЕРЕН" to "NOCH NICHT GEPRÜFT", "ДОБАВИТЬ КОНФИГУРАЦИИ" to "KONFIGURATIONEN HINZUFÜGEN",
    "СЕРВИСЫ ПРОВЕРКИ" to "PRÜFDIENSTE",
    "Отметь сайты, которые должны открываться через VPN. Сервер пройдёт проверку, только если ответили все выбранные сервисы." to "Wähle Websites aus, die über VPN erreichbar sein müssen. Ein Server besteht den Test nur, wenn alle ausgewählten Dienste antworten.",
    "ВЫБРАТЬ ВСЁ" to "ALLE AUSWÄHLEN", "БАЗОВЫЕ" to "GRUNDLEGEND",
    "МАГАЗИНЫ" to "SHOPS", "СОЦСЕТИ" to "SOZIALE NETZWERKE",
    "ВИДЕО / МУЗЫКА" to "VIDEO / MUSIK", "ОТКЛЮЧИТЬ ВСЁ" to "ALLE DEAKTIVIEREN",
    "ДОБАВИТЬ СВОЙ САЙТ" to "EIGENE WEBSITE HINZUFÜGEN", "Название" to "Name",
    "Например, мой сервис" to "Zum Beispiel: mein Dienst", "HTTPS-адрес" to "HTTPS-Adresse",
    "ДОБАВИТЬ СЕРВИС" to "DIENST HINZUFÜGEN",
    "Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает." to "Der Test sendet eine HTTP-GET-Anfrage über den geprüften Server. HTTP-Antworten von 2xx bis 4xx gelten als erreichbar: Eine Website kann wegen ihres Schutzes 403 liefern, obwohl die Verbindung funktioniert.",
    "МАРШРУТИЗАЦИЯ" to "ROUTING", "Какие приложения направлять через VPN." to "Welche Apps das VPN verwenden sollen.",
    "Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении." to "Wähle aus, welche Apps das VPN verwenden. Änderungen gelten ab der nächsten Verbindung.",
    "Найти приложение" to "App suchen", "АДРЕС ПРОВЕРКИ ПИНГА" to "PING-TESTADRESSE",
    "Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки." to "Diese HTTPS-Adresse wird über jeden Server geprüft und zur Latenzberechnung verwendet.",
    "СОХРАНИТЬ" to "SPEICHERN", "СБРОСИТЬ" to "ZURÜCKSETZEN", "ОФОРМЛЕНИЕ" to "DESIGN",
    "Выбери цвет интерфейса" to "Wähle die Oberflächenfarbe", "СВОЙ ЦВЕТ АКЦЕНТА" to "EIGENE AKZENTFARBE",
    "Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок." to "Gib einen HEX-Farbwert ein, um Schaltflächen, Anzeigen und Hervorhebungen anzupassen.",
    "ФОНОВОЕ ИЗОБРАЖЕНИЕ" to "HINTERGRUNDBILD", "СБРОСИТЬ ФОН" to "HINTERGRUND ZURÜCKSETZEN",
    "Готовые темы можно оставить как основу и менять цвет акцента отдельно." to "Du kannst ein Design beibehalten und die Akzentfarbe separat ändern.",
    "ЯЗЫК ПРИЛОЖЕНИЯ" to "APP-SPRACHE", "Системный язык" to "Systemsprache",
    "Главная" to "Startseite", "Серверы" to "Server", "Маршрут" to "Routing", "Спидтест" to "Geschwindigkeitstest", "Настройки" to "Einstellungen", "ПРОВЕРЕНО СЕРВЕРОВ" to "GEPRÜFTE SERVER"
)

private val turkish = mapOf(
    "Разрешить работу в фоне?" to "Arka planda çalışmaya izin verilsin mi?",
    "Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора." to "Android, ekran kilitliyken veya uygulama arka plandayken OnPulse'u kısıtlayabilir. VPN bağlantısının sürmesi için pil kullanımını kısıtlamamayı öneriyoruz. Pil tüketimi biraz artabilir.",
    "НАСТРОИТЬ" to "AYARLA", "ПОЗЖЕ" to "SONRA",
    "СЕРВЕР ВЫХОДА" to "ÇIKIŞ SUNUCUSU", "АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА" to "EN İYİ SUNUCUYU OTOMATİK SEÇ",
    "ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ" to "GÜVENLİ TÜNEL AKTİF",
    "СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ" to "TANI GÜNLÜKLERİNİ KOPYALA",
    "Измерение через активный VPN-туннель" to "Etkin VPN tüneli üzerinden test",
    "Сначала подключи VPN — иначе измерение будет не через туннель." to "Testin tünel üzerinden yapılması için önce VPN'e bağlan.",
    "Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно." to "Test gerçek HTTP indirme ve yükleme işlemleri kullanır. Sonuçlar simüle edilmez.",
    "Удалить подписку?" to "Abonelik silinsin mi?", "УДАЛИТЬ" to "SİL", "ОТМЕНА" to "İPTAL",
    "СЕРВЕРЫ" to "SUNUCULAR", "Поиск сервера" to "Sunucu ara",
    "Название, страна, адрес, протокол" to "Ad, ülke, adres, protokol",
    "ПРОВЕРИТЬ СЕРВЕРЫ" to "SUNUCULARI KONTROL ET", "ПУСК · ВЫБРАННЫЙ СЕРВЕР" to "BAĞLAN · SEÇİLİ SUNUCU",
    "Выбери сервер, который прошёл проверку, чтобы запустить его вручную." to "Elle bağlanmak için kontrolü geçen bir sunucu seç.",
    "Подписок пока нет." to "Henüz abonelik yok.", "ОБН." to "YENİLE",
    "Название группы" to "Grup adı", "Например, Основная" to "Örneğin, Ana",
    "Ссылка на подписку" to "Abonelik bağlantısı", "ОБНОВИТЬ" to "GÜNCELLE",
    "Пока нет серверов" to "Henüz sunucu yok.",
    "Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве." to "Sunucu bağlantıları veya Base64 aboneliği içeren bir dosya içe aktar. Sunucular cihazda saklanır.",
    "ИМПОРТ КОНФИГУРАЦИЙ" to "YAPILANDIRMALARI İÇE AKTAR",
    "По этому фильтру серверов нет. Измени поиск или выбери «Все». " to "Bu filtrede sunucu yok. Aramayı değiştir veya Tümü'nü seç.",
    "ЕЩЁ НЕ ПРОВЕРЕН" to "HENÜZ KONTROL EDİLMEDİ", "ДОБАВИТЬ КОНФИГУРАЦИИ" to "YAPILANDIRMA EKLE",
    "СЕРВИСЫ ПРОВЕРКИ" to "KONTROL HİZMETLERİ",
    "Отметь сайты, которые должны открываться через VPN. Сервер пройдёт проверку, только если ответили все выбранные сервисы." to "VPN üzerinden açılması gereken siteleri seç. Bir sunucu yalnızca seçilen tüm hizmetler yanıt verirse başarılı sayılır.",
    "ВЫБРАТЬ ВСЁ" to "TÜMÜNÜ SEÇ", "БАЗОВЫЕ" to "TEMEL",
    "МАГАЗИНЫ" to "ALIŞVERİŞ", "СОЦСЕТИ" to "SOSYAL",
    "ВИДЕО / МУЗЫКА" to "VİDEO / MÜZİK", "ОТКЛЮЧИТЬ ВСЁ" to "TÜMÜNÜ KAPAT",
    "ДОБАВИТЬ СВОЙ САЙТ" to "ÖZEL SİTE EKLE", "Название" to "Ad",
    "Например, мой сервис" to "Örneğin, hizmetim", "HTTPS-адрес" to "HTTPS adresi",
    "ДОБАВИТЬ СЕРВИС" to "HİZMET EKLE",
    "Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает." to "Kontrol, test edilen sunucu üzerinden HTTP GET isteği gönderir. 2xx–4xx yanıtları erişilebilir sayılır; site koruması bağlantı çalışsa bile 403 döndürebilir.",
    "МАРШРУТИЗАЦИЯ" to "YÖNLENDİRME", "Какие приложения направлять через VPN." to "VPN'i hangi uygulamaların kullanacağını seç.",
    "Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении." to "VPN'i kullanacak uygulamaları seç. Değişiklikler sonraki bağlantıda uygulanır.",
    "Найти приложение" to "Uygulama bul", "АДРЕС ПРОВЕРКИ ПИНГА" to "PING KONTROL ADRESİ",
    "Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки." to "Bu HTTPS adresi her sunucu üzerinden kontrol edilir ve gecikme hesabında kullanılır.",
    "СОХРАНИТЬ" to "KAYDET", "СБРОСИТЬ" to "SIFIRLA", "ОФОРМЛЕНИЕ" to "GÖRÜNÜM",
    "Выбери цвет интерфейса" to "Arayüz rengini seç", "СВОЙ ЦВЕТ АКЦЕНТА" to "ÖZEL VURGU RENGİ",
    "Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок." to "Düğmeleri, göstergeleri ve vurguları değiştirmek için bir HEX rengi gir.",
    "ФОНОВОЕ ИЗОБРАЖЕНИЕ" to "ARKA PLAN GÖRSELİ", "СБРОСИТЬ ФОН" to "ARKA PLANI SIFIRLA",
    "Готовые темы можно оставить как основу и менять цвет акцента отдельно." to "Hazır temayı koruyup vurgu rengini ayrıca değiştirebilirsin.",
    "ЯЗЫК ПРИЛОЖЕНИЯ" to "UYGULAMA DİLİ", "Системный язык" to "Sistem dili",
    "Главная" to "Ana sayfa", "Серверы" to "Sunucular", "Маршрут" to "Yönlendirme", "Спидтест" to "Hız testi", "Настройки" to "Ayarlar", "ПРОВЕРЕНО СЕРВЕРОВ" to "KONTROL EDİLEN SUNUCULAR"
)

@Composable
fun localizedText(source: String): String {
    val language = LocalAppLanguage.current
    return when (language) {
        "en" -> english[source] ?: source
        "de" -> german[source] ?: source
        "tr" -> turkish[source] ?: source
        else -> source
    }
}

fun resolveOnPulseLanguage(systemLanguage: String): String =
    systemLanguage.lowercase().substringBefore('-').let { if (it in setOf("ru", "en", "de", "tr")) it else "ru" }

fun onPulseLanguageName(code: String): String = when (code) {
    "en" -> "English"
    "de" -> "Deutsch"
    "tr" -> "Türkçe"
    else -> "Русский"
}
