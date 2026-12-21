# MovingWorld
A library for minecraft mods that want moving player made structures

Issues are in the Davincis Vessels repo.

Powered by false promises.

From the repository root, use Java 25 and `./gradlew :movingworld:build` to build MovingWorld for Minecraft 26.3.

Use `ChunkAssembler.scan` on the server thread to capture a connected hull. Call `ChunkAssembler.assemble` to verify and remove the source, then `ChunkDisassembler.disassemble` to place it. Both operations return false on failure.

Block entities do not tick in transit.

## License

Apache 2.0. See LICENSE.
