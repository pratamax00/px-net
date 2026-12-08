# PX-Net ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep VPN Service & Manifest components
-keep class com.pratamax.pxnet.core.vpn.PxNetVpnService { *; }
-keep class com.pratamax.pxnet.MainActivity { *; }
-keep class com.pratamax.pxnet.PxNetApplication { *; }
