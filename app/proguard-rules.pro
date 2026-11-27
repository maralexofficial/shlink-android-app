# LinkPilot app-specific R8 rules.
# Add keep rules only when a concrete runtime requirement is introduced.

# OkHttp 4.10 contains optional platform integrations for these TLS providers.
# LinkPilot does not bundle them; Android's platform TLS implementation is used.
# Suppress only missing-class diagnostics for these optional integrations.
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
