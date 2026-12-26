import 'dart:ui';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_mobile_ads/google_mobile_ads.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:firebase_core/firebase_core.dart';
import 'firebase_options.dart';
import 'src/routing/app_router.dart';
import 'src/core/api_client.dart';
import 'src/core/storage_service.dart';
import 'src/core/app_colors.dart';
import 'src/core/widgets/processing_overlay.dart';
import 'src/core/ota_provider.dart';
import 'src/core/theme_provider.dart';
import 'src/core/localization_provider.dart';

final scaffoldMessengerKey = GlobalKey<ScaffoldMessengerState>();
final crashLogNotifier = ValueNotifier<String?>(null);

void _recordCrash(Object error, StackTrace? stack) {
  final entry = '$error\n\n${stack ?? StackTrace.current}';
  final prev = crashLogNotifier.value;
  crashLogNotifier.value = prev == null ? entry : '$prev\n\n---\n\n$entry';
}

void main() async {
  WidgetsFlutterBinding.ensureInitialized();

  try {
    await Firebase.initializeApp(
      options: DefaultFirebaseOptions.currentPlatform,
    );
  } catch (e, st) {
    _recordCrash(e, st);
  }

  FlutterError.onError = (details) {
    FlutterError.presentError(details);
    _recordCrash(details.exception, details.stack);
  };

  PlatformDispatcher.instance.onError = (error, stack) {
    _recordCrash(error, stack);
    return true;
  };

  ErrorWidget.builder = (details) {
    return Material(
      color: const Color(0xFF1A0000),
      child: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(16),
          child: SelectableText(
            'Widget Error:\n${details.exceptionAsString()}\n\n${details.stack ?? ''}',
            style: const TextStyle(color: Colors.redAccent, fontSize: 12),
          ),
        ),
      ),
    );
  };

  try {
    MobileAds.instance.initialize();
  } catch (e, st) {
    _recordCrash(e, st);
  }

  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      statusBarColor: Colors.transparent,
      statusBarIconBrightness: Brightness.dark,
      statusBarBrightness: Brightness.light,
    ),
  );

  final prefs = await SharedPreferences.getInstance();

  runApp(
    ProviderScope(
      overrides: [
        storageServiceProvider.overrideWithValue(StorageService(prefs)),
      ],
      child: const MainApp(),
    ),
  );
}

class MainApp extends ConsumerWidget {
  const MainApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final router = ref.watch(routerProvider);
    final themeMode = ref.watch(themeProvider);
    final locale = ref.watch(localeProvider);

    return MaterialApp.router(
      title: AppConfig.appName,
      debugShowCheckedModeBanner: false,
      scaffoldMessengerKey: scaffoldMessengerKey,
      routerConfig: router,
      themeMode: themeMode,
      locale: locale,
      builder: (context, child) {
        return ValueListenableBuilder<String?>(
          valueListenable: crashLogNotifier,
          builder: (context, crashLog, _) {
            return Stack(
              children: [
                OTAUpdateListener(child: ProcessingOverlay(child: child!)),
                if (crashLog != null)
                  Positioned.fill(
                    child: Material(
                      color: const Color(0xEE1A0000),
                      child: SafeArea(
                        child: Column(
                          children: [
                            Padding(
                              padding: const EdgeInsets.all(12),
                              child: Row(
                                children: [
                                  const Expanded(
                                    child: Text(
                                      'App Error Captured',
                                      style: TextStyle(
                                        color: Colors.redAccent,
                                        fontSize: 16,
                                        fontWeight: FontWeight.bold,
                                      ),
                                    ),
                                  ),
                                  TextButton(
                                    onPressed: () {
                                      Clipboard.setData(
                                        ClipboardData(text: crashLog),
                                      );
                                    },
                                    child: const Text('Copy'),
                                  ),
                                  TextButton(
                                    onPressed: () =>
                                        crashLogNotifier.value = null,
                                    child: const Text('Dismiss'),
                                  ),
                                ],
                              ),
                            ),
                            Expanded(
                              child: SingleChildScrollView(
                                padding: const EdgeInsets.all(12),
                                child: SelectableText(
                                  crashLog,
                                  style: const TextStyle(
                                    color: Colors.white,
                                    fontSize: 12,
                                    fontFamily: 'monospace',
                                  ),
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
              ],
            );
          },
        );
      },
      theme: _buildTheme(Brightness.light, locale: locale),
      darkTheme: _buildTheme(Brightness.dark, locale: locale),
    );
  }

  ThemeData _buildTheme(Brightness brightness, {Locale? locale}) {
    final isDark = brightness == Brightness.dark;
    final baseColor = isDark ? Colors.white : AppColors.foreground;
    final bgColor = isDark ? AppColors.darkBackground : AppColors.background;
    final cardColor = isDark ? AppColors.darkCard : AppColors.card;
    final borderColor = isDark ? AppColors.darkBorder : AppColors.border;
    final mutedColor = isDark ? AppColors.darkMuted : AppColors.muted;
    final mutedForeground = isDark
        ? AppColors.darkMutedForeground
        : AppColors.mutedForeground;

    final isBangla = locale?.languageCode == 'bn';
    final textTheme = isBangla
        ? GoogleFonts.hindSiliguriTextTheme().apply(
            bodyColor: baseColor,
            displayColor: baseColor,
          )
        : ThemeData(brightness: brightness).textTheme.apply(
            fontFamily: 'InstagramSans',
            bodyColor: baseColor,
            displayColor: baseColor,
          );

    return ThemeData(
      useMaterial3: true,
      brightness: brightness,
      fontFamily: isBangla
          ? GoogleFonts.hindSiliguri().fontFamily
          : 'InstagramSans',
      colorScheme: ColorScheme.fromSeed(
        seedColor: AppColors.primary,
        brightness: brightness,
        surface: bgColor,
        onSurface: baseColor,
        primary: AppColors.primary,
        outline: borderColor,
        surfaceContainer: cardColor,
      ),
      scaffoldBackgroundColor: bgColor,
      textTheme: textTheme,

      // Icon Theme
      iconTheme: IconThemeData(color: baseColor, size: 24),

      // Default Material Symbols settings
      extensions: const [],

      // AppBar
      appBarTheme: AppBarTheme(
        backgroundColor: bgColor,
        elevation: 0,
        scrolledUnderElevation: 0,
        surfaceTintColor: Colors.transparent,
        centerTitle: false,
        titleTextStyle:
            (isBangla ? GoogleFonts.hindSiliguri : GoogleFonts.ubuntu)(
              fontWeight: FontWeight.w700,
              fontSize: 20,
              color: baseColor,
            ),
        iconTheme: IconThemeData(color: baseColor),
      ),

      // Card
      cardTheme: CardThemeData(
        color: cardColor,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: BorderSide(color: borderColor, width: 0.5),
        ),
      ),

      // Elevated button defaults
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: AppColors.primary,
          foregroundColor: Colors.white,
          elevation: 0,
          padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 12),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(12),
          ),
          textStyle: (isBangla ? GoogleFonts.hindSiliguri : GoogleFonts.ubuntu)(
            fontWeight: FontWeight.w700,
            fontSize: 16,
          ),
        ),
      ),

      // Outlined button
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: baseColor,
          side: BorderSide(color: borderColor),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(12),
          ),
          textStyle: (isBangla ? GoogleFonts.hindSiliguri : GoogleFonts.ubuntu)(
            fontWeight: FontWeight.w700,
            fontSize: 14,
          ),
        ),
      ),

      // Text button
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          foregroundColor: AppColors.primary,
          textStyle: (isBangla ? GoogleFonts.hindSiliguri : GoogleFonts.ubuntu)(
            fontWeight: FontWeight.w600,
            fontSize: 14,
          ),
        ),
      ),

      // Input decoration
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: mutedColor,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide.none,
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide.none,
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: const BorderSide(color: AppColors.primary, width: 1.5),
        ),
        hintStyle: TextStyle(color: mutedForeground, fontSize: 15),
        labelStyle: TextStyle(color: mutedForeground, fontSize: 14),
        contentPadding: const EdgeInsets.symmetric(
          horizontal: 16,
          vertical: 16,
        ),
      ),

      // Divider
      dividerColor: borderColor,
      dividerTheme: DividerThemeData(
        color: borderColor,
        thickness: 0.5,
        space: 0.5,
      ),

      // FAB
      floatingActionButtonTheme: const FloatingActionButtonThemeData(
        backgroundColor: AppColors.primary,
        foregroundColor: Colors.white,
        elevation: 4,
        shape: CircleBorder(),
      ),

      // Tabs
      tabBarTheme: TabBarThemeData(
        labelColor: baseColor,
        unselectedLabelColor: mutedForeground,
        indicatorColor: AppColors.primary,
        indicatorSize: TabBarIndicatorSize.label,
        dividerColor: Colors.transparent,
        labelStyle: (isBangla ? GoogleFonts.hindSiliguri : GoogleFonts.ubuntu)(
          fontWeight: FontWeight.w700,
          fontSize: 15,
        ),
        unselectedLabelStyle: (isBangla
            ? GoogleFonts.hindSiliguri
            : GoogleFonts.ubuntu)(fontWeight: FontWeight.w400, fontSize: 15),
      ),

      // Bottom Navigation Bar
      bottomNavigationBarTheme: BottomNavigationBarThemeData(
        backgroundColor: bgColor,
        selectedItemColor: AppColors.primary,
        unselectedItemColor: mutedForeground,
        type: BottomNavigationBarType.fixed,
        elevation: 0,
        showSelectedLabels: false,
        showUnselectedLabels: false,
      ),
    );
  }
}

class OTAUpdateListener extends ConsumerStatefulWidget {
  final Widget child;
  const OTAUpdateListener({super.key, required this.child});

  @override
  ConsumerState<OTAUpdateListener> createState() => _OTAUpdateListenerState();
}

class _OTAUpdateListenerState extends ConsumerState<OTAUpdateListener> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      ref.read(otaProvider.notifier).checkForUpdate();
    });
  }

  @override
  Widget build(BuildContext context) {
    ref.listen(otaProvider, (previous, next) {
      if (next.status == OTAStatus.downloading) {
        _showSnackBar(next.message ?? "Downloading update...");
      } else if (next.status == OTAStatus.downloaded) {
        _showSnackBar(
          next.message ?? "Update ready. Please restart the app.",
          isPersistent: true,
        );
      }
    });
    return widget.child;
  }

  void _showSnackBar(String message, {bool isPersistent = false}) {
    scaffoldMessengerKey.currentState?.hideCurrentSnackBar();
    scaffoldMessengerKey.currentState?.showSnackBar(
      SnackBar(
        content: Text(
          message,
          style: const TextStyle(
            fontWeight: FontWeight.w600,
            color: Colors.white,
          ),
        ),
        backgroundColor: AppColors.primary,
        behavior: SnackBarBehavior.floating,
        duration: isPersistent
            ? const Duration(days: 1)
            : const Duration(seconds: 4),
        action: isPersistent
            ? SnackBarAction(
                label: 'Dismiss',
                textColor: Colors.white,
                onPressed: () {
                  scaffoldMessengerKey.currentState?.hideCurrentSnackBar();
                },
              )
            : null,
      ),
    );
  }
}
