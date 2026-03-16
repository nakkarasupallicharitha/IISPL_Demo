
package com.iispl.utility;

import com.iispl.service.SettlementServices;
import com.iispl.service.SettlementServiceImpl;
import com.iispl.entity.Transaction;

import java.math.BigDecimal;
import java.util.Scanner;

public class SettlementUtility {

	public static void main(String[] args) {

		Scanner sc = new Scanner(System.in);
		SettlementServices service = new SettlementServiceImpl();

		int choice = 0;

		do {

			System.out.println("\n================ PAYMENT SETTLEMENT SYSTEM ================");
			System.out.println("1 Capture New Transaction");
			System.out.println("2 View Transaction Ledger");
			System.out.println("3 Run Settlement Window (Create Batch)");
			System.out.println("4 View Settlement Batches");
			System.out.println("5 View Batch Transaction Ledger");
			System.out.println("6 NPCI Clearing House Report");
			System.out.println("7 RBI Final Settlement Report");
			System.out.println("8 Exit System");
			System.out.println("=================================================================");
			System.out.print("Enter Choice: ");

			try {
				choice = Integer.parseInt(sc.nextLine());
			} catch (NumberFormatException e) {
				System.out.println("Invalid input. Please enter a number.");
				continue;
			}

			switch (choice) {

			case 1:

				System.out.println("\nSelect Payment Channel");
				System.out.println("1 UPI (Unified Payments Interface)");
				System.out.println("2 NEFT (National Electronic Funds Transfer)");
				System.out.println("3 IMPS (Immediate Payment Service)");
				System.out.println("4 RTGS (Real Time Gross Settlement)");
				System.out.println("5 CARD NETWORK");

				int ch;

				try {
					ch = Integer.parseInt(sc.nextLine());
				} catch (NumberFormatException e) {
					System.out.println("Invalid channel input.");
					continue;
				}

				Transaction.Channel channel = null;

				switch (ch) {
				case 1:
					channel = Transaction.Channel.UPI;
					break;
				case 2:
					channel = Transaction.Channel.NEFT;
					break;
				case 3:
					channel = Transaction.Channel.IMPS;
					break;
				case 4:
					channel = Transaction.Channel.RTGS;
					break;
				case 5:
					channel = Transaction.Channel.CARD;
					break;
				default:
					System.out.println("Invalid Channel Selected.");
					continue;
				}

				System.out.print("\nEnter Transaction Amount: ");

				BigDecimal amount;

				try {
					amount = new BigDecimal(sc.nextLine());
				} catch (Exception e) {
					System.out.println("Invalid amount entered.");
					continue;
				}

				System.out.println("\nSelect Transaction Type");
				System.out.println("1 Debit (Amount Sent)");
				System.out.println("2 Credit (Amount Received)");

				int drcrChoice;

				try {
					drcrChoice = Integer.parseInt(sc.nextLine());
				} catch (NumberFormatException e) {
					System.out.println("Invalid transaction type.");
					continue;
				}

				Transaction.DrCr drcr = null;

				switch (drcrChoice) {
				case 1:
					drcr = Transaction.DrCr.DR;
					break;
				case 2:
					drcr = Transaction.DrCr.CR;
					break;
				default:
					System.out.println("Invalid Transaction Type.");
					continue;
				}

				System.out.println("\nSelect Transaction Status");
				System.out.println("1 SUCCESS (Completed)");
				System.out.println("2 FAILED (Rejected)");
				System.out.println("3 PENDING (Processing)");

				int statusChoice;

				try {
					statusChoice = Integer.parseInt(sc.nextLine());
				} catch (NumberFormatException e) {
					System.out.println("Invalid status input.");
					continue;
				}

				Transaction.Status status = null;

				switch (statusChoice) {
				case 1:
					status = Transaction.Status.SUCCESS;
					break;
				case 2:
					status = Transaction.Status.FAILED;
					break;
				case 3:
					status = Transaction.Status.PENDING;
					break;
				default:
					System.out.println("Invalid Status.");
					continue;
				}

				System.out.print("\nEnter From Bank: ");
				String fromBank = sc.nextLine().toUpperCase();

				System.out.print("Enter To Bank: ");
				String toBank = sc.nextLine().toUpperCase();

				service.addTransaction(channel, amount, drcr, status, fromBank, toBank);

				System.out.println("\nTransaction Captured Successfully.");
				break;

			case 2:
				System.out.println("\nTransaction Ledger");
				service.getAllTransactions();
				break;

			case 3:
				System.out.println("\nRunning NPCI Settlement Window");
				System.out.println("Processing Eligible Transactions");
				service.createBatch();
				break;

			case 4:
				System.out.println("\nSettlement Batches");
				service.getAllBatches();
				break;

			case 5:

				System.out.print("\nEnter Batch ID: ");
				String batchId = sc.nextLine();

				System.out.println("\nBatch Transaction Ledger");
				service.getTransactionsByBatch(batchId);
				break;

			case 6:

				System.out.print("\nEnter Batch ID: ");
				String batchId1 = sc.nextLine();

				System.out.println("\nNPCI Clearing House Report");
				service.generateNpcClearingReport(batchId1);
				break;

			case 7:

				System.out.print("\nEnter Batch ID: ");
				String batchId2 = sc.nextLine();

				System.out.println("\nRBI Final Settlement Report");
				service.generateRbiSettlementReport(batchId2);
				break;

			case 8:
				System.out.println("\nExiting Settlement System...");
				break;

			default:
				System.out.println("Invalid Choice. Please try again.");
			}

		} while (choice != 8);

		sc.close();
	}
}
