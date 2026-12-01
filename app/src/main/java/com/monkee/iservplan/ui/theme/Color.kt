package com.monkee.iservplan.ui.theme

import androidx.compose.ui.graphics.Color

// ── Brand Palette (Modern Cobalt Blue aligned with AMG/IServ) ───────────
val BrandPrimary          = Color(0xFF2563EB) // Cobalt 600
val BrandPrimaryDark      = Color(0xFF60A5FA) // Cobalt 400 (Dark Theme Primary)
val BrandPrimaryContainer = Color(0xFFDBEAFE)
val BrandPrimaryContainerDark = Color(0xFF1E3A8A)
val BrandOnPrimaryContainer   = Color(0xFF1E40AF)

// ── Neutral Slate Surfaces & Text ────────────────────────────────────────
val LightBackground       = Color(0xFFF8FAFC) // Slate 50
val LightSurface          = Color(0xFFFFFFFF) // Pure white cards
val LightSurfaceElevated  = Color(0xFFF1F5F9) // Slate 100
val LightBorder           = Color(0xFFE2E8F0) // Slate 200
val LightTextPrimary      = Color(0xFF0F172A) // Slate 900
val LightTextSecondary    = Color(0xFF475569) // Slate 600

val DarkBackground        = Color(0xFF0B0F17) // Deep Slate Navy
val DarkSurface           = Color(0xFF111827) // Gray 900
val DarkSurfaceElevated   = Color(0xFF1E293B) // Slate 800
val DarkBorder            = Color(0xFF334155) // Slate 700
val DarkTextPrimary       = Color(0xFFF8FAFC) // Slate 50
val DarkTextSecondary     = Color(0xFF94A3B8) // Slate 400

// ── Semantic Status Colors (Synced with WebView CSS) ─────────────────────
val StatusNormal          = Color(0xFF16A34A) // Emerald 600
val StatusNormalLight     = Color(0xFF22C55E) // Emerald 500
val StatusNormalBgLight   = Color(0xFFF0FDF4)
val StatusNormalBgDark    = Color(0xFF052E16)

val StatusCancelled       = Color(0xFFDC2626) // Red 600
val StatusCancelledLight  = Color(0xFFF87171) // Red 400
val StatusCancelledBgLight = Color(0xFFFEF2F2)
val StatusCancelledBgDark = Color(0xFF450A0A)

val StatusSubstitution    = Color(0xFFD97706) // Amber 600
val StatusSubstitutionLight = Color(0xFFFBBF24)
val StatusEva             = Color(0xFF0284C7) // Sky 600
val StatusEvaLight        = Color(0xFF38BDF8)
val StatusRoomChange      = Color(0xFF7C3AED) // Violet 600
val StatusRoomChangeLight = Color(0xFFA78BFA)

// Legacy aliases kept for compatibility
val Primary = BrandPrimary
val Accent  = StatusNormal
