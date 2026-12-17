import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        File file = new File("test-results.txt");

        try {
            Scanner scanner = new Scanner(file);

            System.out.println("===== AI TEST LOG ASSISTANT =====");
            System.out.println();

            while (scanner.hasNextLine()) { //check if there is another line to read
                String line = scanner.nextLine(); //read the next line from the file
                System.out.println(line);
            }

            scanner.close();

        } catch (FileNotFoundException e) {
            System.out.println("Error: Test results file not found.");
        }
    }
}
