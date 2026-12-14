package com.codecraft.lesson.config;

import com.codecraft.lesson.model.Difficulty;
import com.codecraft.lesson.model.Lesson;
import com.codecraft.lesson.model.OutputMatchMode;
import com.codecraft.lesson.model.RuleKind;
import com.codecraft.lesson.model.StructureRule;
import com.codecraft.lesson.model.TestCase;
import com.codecraft.lesson.repository.LessonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private static final String LOOP = "\\b(for|while)\\s*\\(";

    private final LessonRepository repository;

    public DemoDataLoader(LessonRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(hello(), addTwoNumbers(), evenOrOdd(), countDown(), reverseWord(), largestNumber()));
        log.info("Added 6 demo lessons.");
    }

    private static Lesson lesson(String title, String topic, Difficulty difficulty, OutputMatchMode match,
                                 String theory, String starterCode, List<TestCase> tests, List<StructureRule> rules) {
        Lesson lesson = new Lesson(title, topic, difficulty, theory, starterCode, match);
        lesson.replaceTestCases(tests);
        lesson.replaceStructureRules(rules);
        return lesson;
    }

    private static TestCase example(String input, String expected) {
        return new TestCase(input, expected, false);
    }

    private static TestCase hidden(String input, String expected) {
        return new TestCase(input, expected, true);
    }

    private static Lesson hello() {
        return lesson("Hello, CodeCraft!", "Basics", Difficulty.BEGINNER, OutputMatchMode.EXACT, """
                Every Java program starts in a method called main. Java runs the lines inside main from top to bottom.

                To show text on the screen, use System.out.println. It prints the text and then moves to a new line.

                ```
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Hi there!");
                    }
                }
                ```

                Text in double quotes is called a String. The class must be called Main, because the code runner looks for it.

                Your task: make the program print exactly  Hello, CodeCraft!
                """, """
                public class Main {
                    public static void main(String[] args) {
                        // Print the greeting here

                    }
                }
                """,
                List.of(example("", "Hello, CodeCraft!")),
                List.of(new StructureRule(RuleKind.REQUIRED, "System\\.out\\.print", "Print with System.out.println")));
    }

    private static Lesson addTwoNumbers() {
        return lesson("Add two numbers", "Input and output", Difficulty.BEGINNER, OutputMatchMode.EXACT, """
                Programs often read input. A Scanner reads what the user types; in CodeCraft, the "input" of each test case
                is typed in for you.

                ```
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner in = new Scanner(System.in);
                        int age = in.nextInt();
                        System.out.println("Next year you will be " + (age + 1));
                    }
                }
                ```

                nextInt() reads the next whole number. It skips spaces and new lines, so "3 4" and "3" then "4" on the
                next line both work.

                Your task: read two whole numbers and print their sum, and nothing else.
                """, """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner in = new Scanner(System.in);
                        // Read two numbers and print their sum

                    }
                }
                """,
                List.of(example("3 4", "7"), example("10\n-2", "8"), hidden("-5 -6", "-11"), hidden("1000000 2000000", "3000000")),
                List.of());
    }

    private static Lesson evenOrOdd() {
        return lesson("Even or odd", "Conditions", Difficulty.BEGINNER, OutputMatchMode.IGNORE_CASE, """
                An if statement runs code only when a condition is true. The else part runs when it is false.

                ```
                if (temperature > 30) {
                    System.out.println("Hot");
                } else {
                    System.out.println("Not hot");
                }
                ```

                The remainder operator % gives what is left after dividing: 7 % 2 is 1 and 8 % 2 is 0.
                Careful: for negative numbers it can be negative, so -3 % 2 is -1, not 1.

                Your task: read one whole number and print Even or Odd. Capital letters do not matter in this lesson.
                """, """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner in = new Scanner(System.in);
                        int n = in.nextInt();
                        // Print Even or Odd

                    }
                }
                """,
                List.of(example("4", "Even"), example("7", "Odd"), hidden("0", "Even"), hidden("-3", "Odd")),
                List.of(new StructureRule(RuleKind.REQUIRED, "\\bif\\s*\\(", "Use an if statement")));
    }

    private static Lesson countDown() {
        return lesson("Count down", "Loops", Difficulty.BEGINNER, OutputMatchMode.EXACT, """
                A loop repeats code. A for loop has three parts: where to start, when to keep going, and what changes
                after each round.

                ```
                for (int i = 1; i <= 3; i++) {
                    System.out.println("Round " + i);
                }
                ```

                This prints Round 1, Round 2 and Round 3, each on its own line. To count down, start high and use i--.

                Your task: read a whole number n, print the numbers from n down to 1 (one per line),
                then print Lift off!
                """, """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner in = new Scanner(System.in);
                        int n = in.nextInt();
                        // Count down from n to 1, then print Lift off!

                    }
                }
                """,
                List.of(example("3", "3\n2\n1\nLift off!"), hidden("1", "1\nLift off!"), hidden("5", "5\n4\n3\n2\n1\nLift off!")),
                List.of(new StructureRule(RuleKind.REQUIRED, LOOP, "Use a loop (for or while)")));
    }

    private static Lesson reverseWord() {
        return lesson("Reverse a word", "Strings", Difficulty.INTERMEDIATE, OutputMatchMode.EXACT, """
                A String is a row of characters numbered from 0. text.length() tells how many there are and
                text.charAt(i) gives the character at position i.

                ```
                String word = "cat";
                System.out.println(word.charAt(0));            // c
                System.out.println(word.charAt(word.length() - 1)); // t
                ```

                You can build a new String by adding characters to it in a loop:  result = result + word.charAt(i);

                Your task: read one line of text and print it backwards. Build the reversed text yourself with a loop:
                reverse() is not allowed in this lesson.
                """, """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner in = new Scanner(System.in);
                        String text = in.nextLine();
                        // Print text backwards

                    }
                }
                """,
                List.of(example("hello", "olleh"), example("Java", "avaJ"), hidden("racecar", "racecar"),
                        hidden("CodeCraft 2026", "6202 tfarCedoC")),
                List.of(new StructureRule(RuleKind.REQUIRED, LOOP, "Use a loop (for or while)"),
                        new StructureRule(RuleKind.FORBIDDEN, "\\.reverse\\s*\\(", "Do not use reverse(): build the reversed text with a loop")));
    }

    private static Lesson largestNumber() {
        return lesson("Largest number", "Arrays", Difficulty.INTERMEDIATE, OutputMatchMode.EXACT, """
                An array stores many values of the same type. Its size is fixed when you create it.

                ```
                int[] marks = new int[3];
                marks[0] = 70;
                marks[1] = 85;
                marks[2] = 64;
                System.out.println(marks.length); // 3
                ```

                To find the largest value, remember the biggest one seen so far and compare it with each element.
                Start with the first element, not with 0: what if every number is negative?

                Your task: the first input line is how many numbers follow (n). Read the n numbers into an int array
                and print the largest one.
                """, """
                import java.util.Scanner;

                public class Main {
                    public static void main(String[] args) {
                        Scanner in = new Scanner(System.in);
                        int n = in.nextInt();
                        // Read n numbers into an array, then print the largest

                    }
                }
                """,
                List.of(example("5\n3 9 2 7 4", "9"), example("3\n-4 -2 -8", "-2"), hidden("1\n42", "42"),
                        hidden("6\n5 5 5 5 5 5", "5")),
                List.of(new StructureRule(RuleKind.REQUIRED, "new\\s+int\\s*\\[", "Store the numbers in an int array"),
                        new StructureRule(RuleKind.FORBIDDEN, "Arrays\\.sort|Collections\\.max|\\.stream\\s*\\(",
                                "Find the largest number with a loop (no sorting or streams)")));
    }
}
