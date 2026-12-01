/**
 * Runs every test class and prints a summary.
 * Start it with ./run_tests.sh from the project folder.
 */
public final class AllTests {

    public static void main(String[] args) {
        TestSuite suite = new TestSuite();

        System.out.println("ResourceManagerTest");
        ResourceManagerTest.run(suite);
        System.out.println("WaveManagerTest");
        WaveManagerTest.run(suite);
        System.out.println("LevelLoaderTest");
        LevelLoaderTest.run(suite);
        System.out.println("RegistryTest");
        RegistryTest.run(suite);
        System.out.println("ShopTest");
        ShopTest.run(suite);
        System.out.println("SaveManagerTest");
        SaveManagerTest.run(suite);
        System.out.println("DamageableTest");
        DamageableTest.run(suite);

        System.out.println();
        System.out.println(suite.getPassed() + " passed, " + suite.getFailures().size() + " failed");

        if (!suite.getFailures().isEmpty()) {
            for (String failure : suite.getFailures()) {
                System.out.println("  - " + failure);
            }
            System.exit(1); // non-zero exit code = the test run failed
        }
    }
}
