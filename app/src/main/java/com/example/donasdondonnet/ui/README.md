# Frontend (`ui/`)

Capa de presentación construida con **Jetpack Compose**, **Material Design 3** y patrón **MVVM**.

## Qué va aquí
- `theme/`: Paleta de colores (Tema Claro y Oscuro WCAG), tipografía, formas y soporte dinámico por sensor Lux.
- `components/`: Componentes Compose reutilizables entre pantallas.
- `navigation/`: Rutas fuertemente tipadas y grafos de navegación (Auth, Cliente, Personal/Admin).
- `screens/`: Pantallas organizadas por rol y flujo, cada una con su `Screen`, `ViewModel` y `UiState`.

## Reglas
- Las pantallas `@Composable` no contienen lógica de negocio ni importan Room o Firebase directamente.
- Toda comunicación con datos pasa por `ViewModel` → `domain/`.
