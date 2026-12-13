# Правила R8 для TV-Shot. Compose і AndroidX несуть власні consumer-rules.

# Miracast-приймач (LN-11.6): системна libwfd_jni.so реєструє нативні методи за назвою класу
# й викликає notifyWfdError() через JNI, тож ні назву, ні члени не можна чіпати.
-keep class com.droidlogic.miracast.SinkActivity { *; }
