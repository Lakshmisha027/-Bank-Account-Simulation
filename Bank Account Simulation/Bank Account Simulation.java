import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Account.java
 *
 * Single-file Bank Account Simulation where the public class is Account
 * (contains main) so environments that try to run java Account will succeed.
 *
 * Compile:
 *   javac Account.java
 * Run:
 *   java Account
 *
 * NOTE: File name must be Account.java
 */

/* ------------------ PUBLIC Account class (also contains main) ------------------ */
public class Account {
    private final String accountNumber;
    private final String ownerName;
    private double balance;
    private final List<String> transactionHistory;
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Account(String accountNumber, String ownerName, double initialBalance) {
        this.accountNumber = Objects.requireNonNull(accountNumber);
        this.ownerName = Objects.requireNonNull(ownerName);
        this.balance = Math.max(0.0, initialBalance);
        this.transactionHistory = new ArrayList<>();
        recordTransaction("Account created with balance: " + formatAmount(this.balance));
    }

    public String getAccountNumber() { return accountNumber; }
    public String getOwnerName() { return ownerName; }

    public synchronized double getBalance() { return balance; }

    public synchronized void deposit(double amount) {
        if (amount <= 0) {
            recordTransaction("Failed deposit attempt: " + formatAmount(amount) + " (invalid amount)");
            throw new IllegalArgumentException("Deposit amount must be positive.");
        }
        balance += amount;
        recordTransaction("Deposit: " + formatAmount(amount) + " | New balance: " + formatAmount(balance));
    }

    public synchronized void withdraw(double amount) {
        if (amount <= 0) {
            recordTransaction("Failed withdrawal attempt: " + formatAmount(amount) + " (invalid amount)");
            throw new IllegalArgumentException("Withdrawal amount must be positive.");
        }
        if (amount > balance) {
            recordTransaction("Failed withdrawal attempt: " + formatAmount(amount) + " (insufficient funds)");
            throw new IllegalStateException("Insufficient funds.");
        }
        balance -= amount;
        recordTransaction("Withdraw: " + formatAmount(amount) + " | New balance: " + formatAmount(balance));
    }

    public synchronized void transferTo(Account toAccount, double amount) {
        if (toAccount == null) throw new IllegalArgumentException("Destination account required.");
        if (this == toAccount) throw new IllegalArgumentException("Cannot transfer to same account.");
        if (amount <= 0) {
            recordTransaction("Failed transfer attempt: " + formatAmount(amount) + " to " + toAccount.getAccountNumber() + " (invalid amount)");
            throw new IllegalArgumentException("Transfer amount must be positive.");
        }
        if (amount > balance) {
            recordTransaction("Failed transfer attempt: " + formatAmount(amount) + " to " + toAccount.getAccountNumber() + " (insufficient funds)");
            throw new IllegalStateException("Insufficient funds for transfer.");
        }
        // perform transfer
        this.balance -= amount;
        toAccount.receiveTransfer(this, amount);
        recordTransaction("Transfer out: " + formatAmount(amount) + " to " + toAccount.getAccountNumber() + " | New balance: " + formatAmount(balance));
    }

    // used internally when receiving transfer
    protected synchronized void receiveTransfer(Account fromAccount, double amount) {
        this.balance += amount;
        recordTransaction("Transfer in: " + formatAmount(amount) + " from " + fromAccount.getAccountNumber() + " | New balance: " + formatAmount(balance));
    }

    protected void recordTransaction(String note) {
        String stamp = LocalDateTime.now().format(DTF);
        transactionHistory.add(stamp + " - " + note);
    }

    public void printStatement() {
        System.out.println("-------------------------------------------------");
        System.out.printf("Account: %s | Owner: %s%n", accountNumber, ownerName);
        System.out.println("Current balance: " + formatAmount(balance));
        System.out.println("Transaction history:");
        for (String t : transactionHistory) {
            System.out.println("  " + t);
        }
        System.out.println("-------------------------------------------------");
    }

    protected String formatAmount(double amt) {
        return String.format("₹%.2f", amt);
    }

    @Override
    public String toString() {
        return accountNumber + " (" + ownerName + ") - " + formatAmount(balance);
    }

    /* ------------------ main inside Account - runs the CLI ------------------ */
    public static void main(String[] args) {
        Bank bank = new Bank();
        Scanner sc = new Scanner(System.in);

        // seed demo data
        bank.createAccount("Alice", 5000.0, true, 0.04);
        bank.createAccount("Bob", 2000.0, false, 0.0);

        System.out.println("Welcome to the Bank Account Simulation!");
        boolean exit = false;
        while (!exit) {
            printMenu();
            String choice = sc.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> createAccountCLI(bank, sc);
                    case "2" -> depositCLI(bank, sc);
                    case "3" -> withdrawCLI(bank, sc);
                    case "4" -> transferCLI(bank, sc);
                    case "5" -> printStatementCLI(bank, sc);
                    case "6" -> listAccountsCLI(bank);
                    case "7" -> applyInterestCLI(bank);
                    case "0" -> { exit = true; System.out.println("Goodbye!"); }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            } catch (Exception ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }

        sc.close();
    }

    // CLI helpers used by main
    private static void printMenu() {
        System.out.println("\nMenu:");
        System.out.println("1. Create account");
        System.out.println("2. Deposit");
        System.out.println("3. Withdraw");
        System.out.println("4. Transfer");
        System.out.println("5. Print account statement");
        System.out.println("6. List all accounts");
        System.out.println("7. Apply monthly interest to savings accounts");
        System.out.println("0. Exit");
        System.out.print("Choose: ");
    }

    private static void createAccountCLI(Bank bank, Scanner sc) {
        System.out.print("Owner name: ");
        String name = sc.nextLine().trim();
        System.out.print("Initial balance: ");
        double init = readDouble(sc);
        System.out.print("Savings account? (y/n): ");
        boolean savings = sc.nextLine().trim().equalsIgnoreCase("y");
        double rate = 0.0;
        if (savings) {
            System.out.print("Annual interest rate (e.g., 0.04 for 4%): ");
            rate = readDouble(sc);
        }
        Account acc = bank.createAccount(name, init, savings, rate);
        System.out.println("Created account: " + acc.getAccountNumber() + " for " + acc.getOwnerName());
    }

    private static void depositCLI(Bank bank, Scanner sc) {
        Account a = promptAccount(bank, sc, "Enter account number to deposit into: ");
        System.out.print("Amount to deposit: ");
        double amt = readDouble(sc);
        a.deposit(amt);
        System.out.println("Deposit successful. New balance: " + String.format("₹%.2f", a.getBalance()));
    }

    private static void withdrawCLI(Bank bank, Scanner sc) {
        Account a = promptAccount(bank, sc, "Enter account number to withdraw from: ");
        System.out.print("Amount to withdraw: ");
        double amt = readDouble(sc);
        a.withdraw(amt);
        System.out.println("Withdrawal successful. New balance: " + String.format("₹%.2f", a.getBalance()));
    }

    private static void transferCLI(Bank bank, Scanner sc) {
        Account from = promptAccount(bank, sc, "From account number: ");
        Account to = promptAccount(bank, sc, "To account number: ");
        System.out.print("Amount to transfer: ");
        double amt = readDouble(sc);
        from.transferTo(to, amt);
        System.out.println("Transfer complete.");
    }

    private static void printStatementCLI(Bank bank, Scanner sc) {
        Account a = promptAccount(bank, sc, "Enter account number: ");
        a.printStatement();
    }

    private static void listAccountsCLI(Bank bank) {
        System.out.println("Accounts in bank:");
        for (Account a : bank.listAllAccounts()) {
            System.out.println("  " + a);
        }
    }

    private static void applyInterestCLI(Bank bank) {
        for (Account a : bank.listAllAccounts()) {
            if (a instanceof SavingsAccount sa) {
                sa.applyMonthlyInterest();
                System.out.printf("Applied monthly interest to %s (rate %.2f%%) - new balance: ₹%.2f%n",
                        sa.getAccountNumber(), sa.getInterestRateAnnual() * 100, sa.getBalance());
            }
        }
    }

    private static Account promptAccount(Bank bank, Scanner sc, String prompt) {
        System.out.print(prompt);
        String accNum = sc.nextLine().trim();
        Account a = bank.findAccount(accNum);
        if (a == null) throw new NoSuchElementException("Account not found: " + accNum);
        return a;
    }

    private static double readDouble(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim();
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException ex) {
                System.out.print("Invalid number. Try again: ");
            }
        }
    }
}

/* ------------------ SavingsAccount extends Account ------------------ */
class SavingsAccount extends Account {
    private double interestRateAnnual; // e.g., 0.04 for 4% p.a.

    public SavingsAccount(String accountNumber, String ownerName, double initialBalance, double interestRateAnnual) {
        super(accountNumber, ownerName, initialBalance);
        this.interestRateAnnual = Math.max(0.0, interestRateAnnual);
    }

    // apply monthly interest (simple interest for demo)
    public void applyMonthlyInterest() {
        double monthlyRate = interestRateAnnual / 12.0;
        double interest = getBalance() * monthlyRate;
        if (interest > 0) {
            deposit(interest); // deposit records the transaction
        } else {
            // small balances or zero rate: record no interest
            // (we can call protected method recordTransaction via a simple withdraw-deposit trick is not necessary)
            // As a workaround, simply add a small note via deposit(0) would be invalid; so we skip.
        }
    }

    public double getInterestRateAnnual() { return interestRateAnnual; }
    public void setInterestRateAnnual(double r) { if (r >= 0) interestRateAnnual = r; }
}

/* ------------------ Simple Bank to hold accounts ------------------ */
class Bank {
    private final Map<String, Account> accounts = new LinkedHashMap<>();
    private int nextAccountNumber = 1001;

    public synchronized Account createAccount(String ownerName, double initialBalance, boolean savings, double interestRate) {
        String accNum = String.valueOf(nextAccountNumber++);
        Account a;
        if (savings) {
            a = new SavingsAccount(accNum, ownerName, initialBalance, interestRate);
        } else {
            a = new Account(accNum, ownerName, initialBalance);
        }
        accounts.put(accNum, a);
        return a;
    }

    public Account findAccount(String accNumber) {
        return accounts.get(accNumber);
    }

    public Collection<Account> listAllAccounts() {
        return accounts.values();
    }
}
