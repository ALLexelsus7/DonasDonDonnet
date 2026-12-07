# Setup de la capa `data/`

## 1. Gradle (versions catalog o directo; usa las últimas versiones estables)

**build.gradle.kts (proyecto)**
```kotlin
plugins {
    id("com.google.devtools.ksp") version "<ksp-version>" apply false
    id("com.google.gms.google-services") version "<gms-version>" apply false
}
```

**app/build.gradle.kts**
```kotlin
plugins {
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    // Room
    implementation("androidx.room:room-runtime:<room>")
    implementation("androidx.room:room-ktx:<room>")
    ksp("androidx.room:room-compiler:<room>")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:<datastore>")

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:<bom>"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // .await() para Tasks de Firebase
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:<coroutines>")
}
```
Coloca `google-services.json` en `app/` (Firebase Console → Authentication: habilita Email/Password; Firestore: crea la base).

## 2. Inicializar
Con acceso directo (sin Hilt), en `DonasApplication.kt`:
```kotlin
class DonasApplication : Application() {
    val database by lazy { AppDatabase.getInstance(this) }          // el seed corre solo al crearse la BD
    val prefs by lazy { UserPreferencesDataStore(this) }
    val authDs by lazy { FirebaseAuthDataSource() }
    val firestoreDs by lazy { FirestoreDataSource() }
}
```
Con Hilt, en `DatabaseModule.kt`: `@Provides @Singleton fun db(@ApplicationContext c: Context) = AppDatabase.build(c)` y provee cada DAO con `db.xxxDao()`.

## 3. Flujo de registro (ejemplo para el repositorio)
```kotlin
val uid = authDs.register(email, password).getOrThrow()
val localId = db.userDao().registerCustomer(UserEntity(firebaseUid = uid, name = name, email = email, phone = phone))
firestoreDs.saveUser(UserDto(uid = uid, name = name, email = email, phone = phone, role = "CUSTOMER",
    createdAt = System.currentTimeMillis(), customerProfile = CustomerProfileDto(0)))
prefs.saveSession(localId, uid, UserRole.CUSTOMER)
```

## 4. Datos demo
El seed crea a `valeria@donas.mx` (cliente, 4,200 pts) y `luis@donas.mx` (staff). Para poder entrar con ellos, créalos también en Firebase Auth con esos correos; al iniciar sesión, vincula `firebaseUid` con `userDao.getByEmail(...)`.

## 5. Reglas mínimas de Firestore (punto de partida)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {
    function signedIn() { return request.auth != null; }
    function isStaff() { return signedIn() && get(/databases/$(db)/documents/users/$(request.auth.uid)).data.role == 'EMPLOYEE'; }
    match /users/{uid}      { allow read: if signedIn() && (request.auth.uid == uid || isStaff()); allow create: if request.auth.uid == uid; allow update: if request.auth.uid == uid || isStaff(); }
    match /categories/{id}, /products/{id}, /seasons/{id}, /loyalty_settings/{id} { allow read: if true; allow write: if isStaff(); }
    match /orders/{id}      { allow create: if signedIn(); allow read: if signedIn() && (resource.data.userUid == request.auth.uid || isStaff()); allow update: if isStaff(); }
    match /coupons/{id}     { allow read: if signedIn(); allow write: if signedIn(); }
    match /{col}/{id}       { allow read, write: if signedIn(); }
  }
}
```
(Afínalas antes de producción.)
