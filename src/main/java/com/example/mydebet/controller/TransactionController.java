package com.example.mydebet.controller;

import com.example.mydebet.dto.TransactionDTO;
import com.example.mydebet.model.Transaction;
import com.example.mydebet.model.TransactionType;
import com.example.mydebet.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.util.List;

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
    public String reorderTransactions(@RequestParam List<Long> transactionIds,
                                      RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("info", "Порядок изменен. Проверьте даты транзакций.");
        return "redirect:/";
    }
}
