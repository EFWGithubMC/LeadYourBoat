# LeadYourBoat
A Minecraft 1.12.2 Forge mod that makes boats leadable. Forge handles sneak-right-click interactions; MixinBooter adds leash NBT serialization hooks to `Entity`.

Sneak-right-click a boat with a lead to attach it to yourself. Sneak-right-click
your own leashed boat again with any item or an empty hand to release it. Boats
use vanilla-style leash rendering and tension: the rope pulls beyond six blocks
and breaks, dropping the lead, beyond ten blocks.

## Development setup

This project uses Forge `1.12.2-14.23.5.2864`, MixinGradle `0.7-SNAPSHOT`,
and MixinBooter `8.9`. Use Java 8 with the supplied Gradle wrapper. For
development runs, Gradle resolves MixinBooter from CleanroomMC's Maven
repository. Distribute the mod with MixinBooter 8.9 or a compatible later
version installed as a separate mod; it is not bundled into this mod's jar.
