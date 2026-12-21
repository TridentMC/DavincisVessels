# MovingWorld

From the repository root, use Java 25 and `./gradlew :movingworld:build` to build MovingWorld for Minecraft 26.3. Run `./gradlew runGameTestServer` for the integration tests.

Use `MobileStructure.scan` on the server thread to capture a connected hull. Call `MobileStructure.assemble` to verify and remove the source, then `disassemble` to place it. Both operations return false on failure.

Block entities do not tick in transit.

## License

Apache 2.0. See LICENSE.
