Moba Companion Card 360 build fix

This patch removes the unsupported explicit import for PointerInputChange.consume().
The change.consume() call remains; with the project's Compose BOM, consume() is available as a member.

Copy this patch into the root of the existing Mega-Collector-v1 repository.
Only CardInspectScreen.kt is included.
