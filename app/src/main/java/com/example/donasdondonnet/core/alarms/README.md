# Alarms & Scheduled Work (`core/alarms/`)

Programación de recordatorios con **AlarmManager** y tareas en segundo plano con **WorkManager**.

## Qué va aquí
- `PickupReminderScheduler.kt`: Programa el recordatorio para que el cliente recoja su pedido recién horneado a la hora acordada.
- `PickupAlarmReceiver.kt` (`BroadcastReceiver`) y/o `PickupReminderWorker.kt` (`CoroutineWorker`).
