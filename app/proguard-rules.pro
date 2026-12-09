# PX-Net ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep VPN Service, Quick Settings Tile, Boot Receiver, JobService & Manifest components
-keep class com.pratamax.pxnet.core.vpn.PxNetVpnService { *; }
-keep class com.pratamax.pxnet.core.vpn.PxNetTileService { *; }
-keep class com.pratamax.pxnet.core.vpn.BlocklistSyncJobService { *; }
-keep class com.pratamax.pxnet.core.vpn.BootReceiver { *; }
-keep class com.pratamax.pxnet.MainActivity { *; }
-keep class com.pratamax.pxnet.PxNetApplication { *; }
