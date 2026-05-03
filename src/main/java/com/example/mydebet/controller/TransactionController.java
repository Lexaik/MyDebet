package com.example.mydebet.controller;

import com.example.mydebet.dto.TransactionDTO;
import com.example.mydebet.model.Transaction;
import com.example.mydebet.model.TransactionType;
import com.example.mydebet.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class TransactionController {

    @Autowired
    private TransactionService transactionService;

    @GetMapping("/")
    public String index(Model model) {
        List<Transaction> transactions = transactionService.getTransactionsWithWarning();
        double currentBalance = transactionService.getBalanceUpToDate(LocalDate.now());

        model.addAttribute("transactions", transactions);
        model.addAttribute("currentBalance", currentBalance);
        model.addAttribute("transactionDTO", new TransactionDTO());

        return "index";
    }

    @PostMapping("/transaction/add")
    public String addTransaction(@Valid @ModelAttribute("transactionDTO") TransactionDTO transactionDTO,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            List<Transaction> transactions = transactionService.getTransactionsWithWarning();
            double currentBalance = transactionService.getBalanceUpToDate(LocalDate.now());

            model.addAttribute("transactions", transactions);
            model.addAttribute("currentBalance", currentBalance);
            model.addAttribute("error", "Пожалуйста, исправьте ошибки в форме");
            return "index";
        }

        Transaction transaction = new Transaction();
        transaction.setDescription(transactionDTO.getDescription());
        transaction.setAmount(transactionDTO.getAmount());
        transaction.setDate(transactionDTO.getDate());
        transaction.setType(TransactionType.valueOf(transactionDTO.getType()));
        transaction.setCategory(transactionDTO.getCategory());

        transactionService.saveTransaction(transaction);
        redirectAttributes.addFlashAttribute("success", "Операция успешно добавлена!");

        return "redirect:/";
    }

    @PostMapping("/transaction/update/{id}")
    public String updateTransaction(@PathVariable Long id,
                                    @Valid @ModelAttribute("transactionDTO") TransactionDTO transactionDTO,
                                    BindingResult result,
                                    RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Ошибка валидации");
            return "redirect:/";
        }

        Transaction transaction = transactionService.getTransactionById(id);
        if (transaction != null) {
            transaction.setDescription(transactionDTO.getDescription());
            transaction.setAmount(transactionDTO.getAmount());
            transaction.setDate(transactionDTO.getDate());
            transaction.setType(TransactionType.valueOf(transactionDTO.getType()));
            transaction.setCategory(transactionDTO.getCategory());
            transactionService.saveTransaction(transaction);
            redirectAttributes.addFlashAttribute("success", "Операция обновлена!");
        }

        return "redirect:/";
    }

    @GetMapping("/transaction/delete/{id}")
    public String deleteTransaction(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        transactionService.deleteTransaction(id);
        redirectAttributes.addFlashAttribute("success", "Операция удалена!");
        return "redirect:/";
    }

    @PostMapping("/transaction/reorder")
    public String reorderTransactions(@RequestParam(value = "transactionIds", required = false) List<Long> transactionIds,
                                      RedirectAttributes redirectAttributes) {

        if (transactionIds == null || transactionIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Нет транзакций для оптимизации");
            return "redirect:/";
        }

        try {
            List<Transaction> allTransactions = transactionService.getAllTransactions();

            List<Transaction> incomes = allTransactions.stream()
                    .filter(t -> t.getType() == TransactionType.INCOME)
                    .sorted(Comparator.comparing(Transaction::getDate))
                    .collect(Collectors.toList());

            List<Transaction> expenses = allTransactions.stream()
                    .filter(t -> t.getType() == TransactionType.EXPENSE)
                    .sorted(Comparator.comparing(Transaction::getDate))
                    .collect(Collectors.toList());

            LocalDate currentDate = LocalDate.now();
            double runningBalance = 0;

            for (Transaction income : incomes) {
                runningBalance += income.getAmount();
            }

            for (Transaction expense : expenses) {
                if (expense.getAmount() > runningBalance) {
                    expense.setDate(currentDate.plusDays(30));
                    runningBalance -= expense.getAmount();
                    transactionService.saveTransaction(expense);
                }
            }

            redirectAttributes.addFlashAttribute("success",
                    "Оптимизация выполнена! Расходы, превышающие бюджет, перенесены на будущие даты.");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка при оптимизации: " + e.getMessage());
        }

        return "redirect:/";
    }

    @GetMapping("/api/transactions")
    @ResponseBody
    public List<Transaction> getTransactionsApi() {
        return transactionService.getTransactionsWithWarning();
    }

    @PostMapping("/api/transaction/add")
    @ResponseBody
    public ResponseEntity<?> addTransactionApi(@RequestBody TransactionDTO transactionDTO) {
        Transaction transaction = new Transaction();
        transaction.setDescription(transactionDTO.getDescription());
        transaction.setAmount(transactionDTO.getAmount());
        transaction.setDate(transactionDTO.getDate());
        transaction.setType(TransactionType.valueOf(transactionDTO.getType()));
        transaction.setCategory(transactionDTO.getCategory());

        transactionService.saveTransaction(transaction);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/transaction/optimize")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> optimizeSelectedTransactions(
            @RequestBody List<Long> transactionIds) {

        Map<String, Object> response = new HashMap<>();
        int optimizedCount = 0;

        try {
            for (Long id : transactionIds) {
                Transaction transaction = transactionService.getTransactionById(id);
                if (transaction != null && transaction.getType() == TransactionType.EXPENSE) {
                    transaction.setDate(LocalDate.now().plusDays(30));
                    transactionService.saveTransaction(transaction);
                    optimizedCount++;
                }
            }

            response.put("success", true);
            response.put("optimizedCount", optimizedCount);
            response.put("message", "Оптимизация выполнена успешно");

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/transaction/optimize-all")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> optimizeAllProblematicTransactions() {

        Map<String, Object> response = new HashMap<>();
        int optimizedCount = 0;

        try {
            List<Transaction> transactions = transactionService.getTransactionsWithWarning();
            double runningBalance = transactionService.getBalanceUpToDate(LocalDate.now());

            for (Transaction transaction : transactions) {
                if (transaction.getType() == TransactionType.EXPENSE &&
                        transaction.getAmount() > runningBalance) {
                    transaction.setDate(LocalDate.now().plusDays(30));
                    transactionService.saveTransaction(transaction);
                    optimizedCount++;
                } else if (transaction.getType() == TransactionType.EXPENSE) {
                    runningBalance -= transaction.getAmount();
                } else if (transaction.getType() == TransactionType.INCOME) {
                    runningBalance += transaction.getAmount();
                }
            }

            response.put("success", true);
            response.put("optimizedCount", optimizedCount);
            response.put("message", "Все проблемные расходы оптимизированы");

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/transaction/optimize-all-problematic")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> optimizeAllProblematic() {
        Map<String, Object> response = new HashMap<>();
        int optimizedCount = 0;

        try {
            // Получаем все транзакции с предупреждениями
            List<Transaction> allTransactions = transactionService.getTransactionsWithWarning();
            double runningBalance = transactionService.getBalanceUpToDate(LocalDate.now());

            for (Transaction transaction : allTransactions) {
                if (transaction.getType() == TransactionType.INCOME) {
                    runningBalance += transaction.getAmount();
                } else if (transaction.getType() == TransactionType.EXPENSE) {
                    // Если расход делает баланс отрицательным
                    if (runningBalance - transaction.getAmount() < 0) {
                        // Переносим расход на 30 дней вперед от самой поздней даты дохода
                        LocalDate maxIncomeDate = allTransactions.stream()
                                .filter(t -> t.getType() == TransactionType.INCOME)
                                .map(Transaction::getDate)
                                .max(LocalDate::compareTo)
                                .orElse(LocalDate.now());

                        transaction.setDate(maxIncomeDate.plusDays(7));
                        transactionService.saveTransaction(transaction);
                        optimizedCount++;
                    } else {
                        runningBalance -= transaction.getAmount();
                    }
                }
            }

            response.put("success", true);
            response.put("optimizedCount", optimizedCount);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/transaction/smart-optimize")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> smartOptimize() {
        Map<String, Object> response = new HashMap<>();

        try {
            List<Transaction> allTransactions = transactionService.getAllTransactions();

            // Разделяем доходы и расходы
            List<Transaction> incomes = allTransactions.stream()
                    .filter(t -> t.getType() == TransactionType.INCOME)
                    .sorted(Comparator.comparing(Transaction::getDate))
                    .collect(Collectors.toList());

            List<Transaction> expenses = allTransactions.stream()
                    .filter(t -> t.getType() == TransactionType.EXPENSE)
                    .sorted(Comparator.comparing(Transaction::getDate))
                    .collect(Collectors.toList());

            // Перераспределяем расходы после доходов
            LocalDate currentDate = LocalDate.now();
            int movedCount = 0;
            double cumulativeIncome = 0;
            double cumulativeExpense = 0;

            // Суммируем все доходы
            for (Transaction income : incomes) {
                cumulativeIncome += income.getAmount();
            }

            // Перераспределяем расходы
            for (Transaction expense : expenses) {
                if (cumulativeExpense + expense.getAmount() > cumulativeIncome) {
                    // Переносим расход на будущую дату
                    expense.setDate(currentDate.plusDays(30));
                    transactionService.saveTransaction(expense);
                    movedCount++;
                } else {
                    cumulativeExpense += expense.getAmount();
                }
            }

            response.put("success", true);
            response.put("movedCount", movedCount);
            response.put("incomeCount", incomes.size());
            response.put("currentBalance", cumulativeIncome - cumulativeExpense);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/clear-cache")
    public String clearCache(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("success", "Кэш очищен! Страница будет перезагружена.");
        return "redirect:/?clear=" + System.currentTimeMillis();
    }
}
