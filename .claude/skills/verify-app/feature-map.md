# Traveler app feature map

How to reach each screen in the dev flavor. Source of truth: `NavigationKeys.kt`, `MainNavigation.kt`, `ui/`. Keep this file in sync when a screen or entry point changes.

There are no test tags: find elements by their Spanish text with `screen.sh`.

## Screens

| Screen (key) | How to reach it | What to look at |
| --- | --- | --- |
| Acceso (`Access`) | App start with no saved trip | "Hola, viajero", Teléfono (10 digits), Código del viaje, "Ver mi viaje". Errors under the fields (e.g. wrong phone or code: "El teléfono o el código no son correctos."). |
| Mi viaje (`MyTrip`) | After redeeming a code; app start with a saved trip | Status ("Próximo viaje", "En curso", "Día N de M", "Terminado"), Salida/Regreso/Destino, traveler card ("Hola, …", ASIENTO, "Subes en" with "Cómo llegar" when the point has a location (opens Maps), Autobús), "Ahora"/"Sigue" card, "Sobre el viaje" (Leer más/menos), Avisos row (latest title, count of new ones), urgent banner (unseen urgent notice of the last 2 h), tiles Itinerario, Qué incluye, Galería. Pull to refresh works with no hint text; the update time shows only offline ("Sin conexión · Mostrando lo guardado, actualizado hace …"), here and in the other screens. |
| Itinerario (`Itinerary`) | Mi viaje > Itinerario | Day chips "Hoy"/"Día N", "Ahora"/"Sigue"/"Terminó HH:mm", "Sin hora", "Cómo llegar" (opens Maps: come back with BACK). |
| Avisos (`Announcements`) | Mi viaje > Avisos, the urgent banner, or tapping a notice notification | Newest first; "Urgente" + red border, kind label, blue dot "Nuevo", time in the trip zone ("Ayer HH:mm"), author or "Viajeros Ligeros", "editado HH:mm", "<actividad> · ver en el itinerario" (opens Itinerario on that activity, key `ItineraryAt`). Empty: "Todavía no hay avisos". Opening it marks all as seen. |
| Notificaciones (`NotificationsPermission`) | Once, on Mi viaje, on Android 13+ without the permission; to see it again: `adb shell run-as <pkg> rm shared_prefs/app.xml` (only the asked flag, not the trip) | "Activar notificaciones" opens Android's prompt, "Ahora no". |
| Qué incluye (`Included`) | Mi viaje > Qué incluye | "Incluye" / "No incluye" groups. |
| Fotos (`Gallery`) | Mi viaje > Fotos | Photos open in the browser, videos in YouTube (they leave the app: come back with BACK). Empty: "Aún no hay fotos." |
| Código nuevo (`NewCode`) | Mi viaje > "Poner código nuevo", shown after the CRM regenerates the code ("Tu código del viaje cambió") | Phone prefilled, Código del viaje, "Actualizar"; "Tu viaje sigue guardado aunque no lo actualices." |

## Local trips (2026-12-17)

Codes and traveler phones are not stored here: ask the user (the CRM generates the code in the trip's detail). Trips that have an active code:

| Trip | State | Good for |
| --- | --- | --- |
| Sierra Chincua, Tlalpujahua y Morelia | published, 18–20 Dec 2026, 46 travelers, 22 activities | Long names, full itinerary, "Próximo viaje". |
| Cañón de Santa Elena, Chihuahua | in_progress, 8 Dec 2026 – 31 Jan 2027, 10 travelers, 3 activities | "En curso", "Ahora"/"Sigue" (the coordinator marks activities from the coordinator app). |

"Ahora" follows the coordinator's marks (`started_at`/`finished_at`); set them from the coordinator app, or ask before any SQL. A revoked code is produced by regenerating the code in the CRM.

The list changes as the user works in the CRM; check it read-only:
`docker exec supabase_db_viajeros-ligeros-bun psql -U postgres -tAc "select t.destination, t.status, t.start_date, t.end_date from travel_access_codes c join travels t on t.id=c.travel_id where c.revoked_at is null and t.status in ('published','in_progress')"`

## Notices and push (2026-12-17)

Local notices: insert rows in `public.travel_announcements` (ask first; `created_by` needs an `auth.users` id, delete them afterwards). The local `send-announcement` function runs with `FCM_VALIDATE_ONLY=true`: FCM checks the token but delivers nothing, so `push_sent_count` = 1 with no notification. Real pushes: `qa` flavor against stage, with the user's OK, and the CRM session sending from stage. Registered tokens: `select count(*) from public.traveler_push_tokens` (read-only). Read a notification without opening the shade: `adb shell dumpsys notification --noredact | grep -A40 "NotificationRecord.*pkg=<pkg>"`.
