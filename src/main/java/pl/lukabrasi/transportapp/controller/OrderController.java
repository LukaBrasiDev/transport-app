package pl.lukabrasi.transportapp.controller;

import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import pl.lukabrasi.transportapp.auth.services.UserSession;
import pl.lukabrasi.transportapp.form.MonthForm;
import pl.lukabrasi.transportapp.form.OrderForm;
import pl.lukabrasi.transportapp.form.RangeForm;
import pl.lukabrasi.transportapp.form.ReportForm;
import pl.lukabrasi.transportapp.model.Order;
import pl.lukabrasi.transportapp.model.User;
import pl.lukabrasi.transportapp.service.OrderService;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.StringWriter;
import java.net.UnknownHostException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Controller
public class OrderController {


    final OrderService orderService;
    final UserSession userSession;

    @Autowired
    public OrderController(UserSession userSession, OrderService orderService) {
        this.userSession = userSession;
        this.orderService = orderService;
    }

    @GetMapping("/zlecenia")
    public String getOrders(Model model,
                            Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
            Page<Order> orderPage = orderService.getOrders(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", "none");
            model.addAttribute("checkSelectM", "inter");
            model.addAttribute("checkSelectK", "country");
            model.addAttribute("checkSelectI", "import");

            return "order";
    }

    @GetMapping("/zlecenia/ceny_niepotwierdzone")
    public String getOrdersCeny (Model model,
                            Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.getNotconfirmedPrices(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        model.addAttribute("radioSelect", "none");
        model.addAttribute("checkSelectM", "inter");
        model.addAttribute("checkSelectK", "country");
        return "order";
    }

    @GetMapping("/naszeauta")
    public String getOurCars(Model model,
                            Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.findAllMTW(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "import";
    }

    @PostMapping("/zlecenia/tydzien")
    public String getOrdersInWeek(@ModelAttribute RangeForm rangeForm,
                                  Model model,
                                  Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String selection = rangeForm.getRadioSelect()+rangeForm.getCheckSelectM()+rangeForm.getCheckSelectK()+rangeForm.getCheckSelectI();
        if (selection.equals("allweekintercountryimport") || selection.equals("allweeknullnullnull")) {
            Page<Order> orderPage = orderService.findCurrentWeekAll(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("allweekinternullnull")) {
            Page<Order> orderPage = orderService.findCurrentWeekAllInter(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("allweekinternullimport")) {
            Page<Order> orderPage = orderService.findCurrentWeekAllInterImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("allweeknullcountrynull")) {
            Page<Order> orderPage = orderService.findCurrentWeekAllCountry(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("allweeknullcountryimport")) {
            Page<Order> orderPage = orderService.findCurrentWeekAllCountryImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("allweeknullnullimport")) {
            Page<Order> orderPage = orderService.findCurrentWeekAllImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("nonenullcountrynull")) {
            Page<Order> orderPage = orderService.findCurrentWeekNotSoldCountry(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("nonenullcountryimport")) {
            Page<Order> orderPage = orderService.findCurrentWeekNotSoldCountryImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("noneinternullnull")) {
            Page<Order> orderPage = orderService.findCurrentWeekNotSoldInter(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("noneinternullimport")) {
            Page<Order> orderPage = orderService.findCurrentWeekNotSoldInterImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("nonenullnullimport")) {
            Page<Order> orderPage = orderService.findCurrentWeekNotSoldImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else {
            Page<Order> orderPage = orderService.findCurrentWeekNotSold(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
    }

    @GetMapping("/naszeauta/tydzien")
    public String getOrdersInWeekMTW(@ModelAttribute RangeForm rangeForm,
                                  Model model,
                                  Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
            Page<Order> orderPage = orderService.findCurrentWeekMTW(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("drivers", orderService.getOurDrivers());
            model.addAttribute("driversFreeWeek", orderService.getDriversFreeWeek());
            model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
            return "import";

    }

    @GetMapping("/naszeauta/tydzienbrak")
    public String getOrdersInWeekMTWempty(@ModelAttribute RangeForm rangeForm,
                                     Model model,
                                     Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.findCurrentWeekMTWempty(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "import";

    }

    @PostMapping("/zlecenia/tydzien/poprzedni")
    public String getOrdersInPreviousWeek(@ModelAttribute RangeForm rangeForm,
                                  Model model,
                                  Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String selection = rangeForm.getRadioSelect()+rangeForm.getCheckSelectM()+rangeForm.getCheckSelectK()+rangeForm.getCheckSelectI();
        if (selection.equals("allweekintercountryimport") || selection.equals("allweeknullnullnull")) {
             Page<Order> orderPage = orderService.findPreviousWeekAll(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweekinternullnull")) {
            Page<Order> orderPage = orderService.findPreviousWeekAllInter(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweekinternullimport")) {
            Page<Order> orderPage = orderService.findPreviousWeekAllInterImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }


        else if (selection.equals("allweeknullcountrynull")) {
            Page<Order> orderPage = orderService.findPreviousWeekAllCountry(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweeknullcountryimport")) {
            Page<Order> orderPage = orderService.findPreviousWeekAllCountryImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweeknullnullimport")) {
            Page<Order> orderPage = orderService.findPreviousWeekAllImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("noneinternullnull")) {
            Page<Order> orderPage = orderService.findPreviousWeekNotSoldInter(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("noneinternullimport")) {
            Page<Order> orderPage = orderService.findPreviousWeekNotSoldInterImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("nonenullcountrynull")) {
            Page<Order> orderPage = orderService.findPreviousWeekNotSoldCountry(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("nonenullcountryimport")) {
            Page<Order> orderPage = orderService.findPreviousWeekNotSoldCountryImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("nonenullnullimport")) {
            Page<Order> orderPage = orderService.findPreviousWeekNotSoldImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else {
            Page<Order> orderPage = orderService.findPreviousWeekNotSold(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
    }

    @GetMapping("/naszeauta/tydzien/poprzedni")
    public String getOrdersPreviousWeekMTWonly(
                                     Model model,
                                     Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.findPreviousWeekMTW(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("drivers", orderService.getOurDrivers());
        model.addAttribute("driversFreeWeek", orderService.getDriversFreePreviousWeek());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "import";

    }

    @GetMapping("/naszeauta/tydzien/2poprzednie")
    public String getOrdersTwoPreviousWeekMTW(Model model,
                                           Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.find2PreviousWeekMTW(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "import";

    }

    @GetMapping("/naszeauta/tydzien/3poprzednie")
    public String getOrders3PreviousWeekMTW(Model model,
                                              Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.find3PreviousWeekMTW(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "import";

    }

    @PostMapping("/zlecenia/tydzien/nastepny")
    public String getOrdersInNextWeek(@ModelAttribute RangeForm rangeForm,
                                  Model model,
                                  Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String selection = rangeForm.getRadioSelect()+rangeForm.getCheckSelectM()+rangeForm.getCheckSelectK()+rangeForm.getCheckSelectI();
        if (selection.equals("allweekintercountryimport") || selection.equals("allweeknullnullnull")) {
            Page<Order> orderPage = orderService.findNextWeekAll(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
        else if (selection.equals("allweekinternullnull")) {
            Page<Order> orderPage = orderService.findNextWeekAllInter(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweekinternullimport")) {
            Page<Order> orderPage = orderService.findNextWeekAllInterImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweeknullcountrynull")) {
            Page<Order> orderPage = orderService.findNextWeekAllCountry(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweeknullcountryimport")) {
            Page<Order> orderPage = orderService.findNextWeekAllCountryImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("allweeknullnullimport")) {
            Page<Order> orderPage = orderService.findNextWeekAllImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("noneinternullnull")) {
            Page<Order> orderPage = orderService.findNextWeekNotSoldInter(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("noneinternullimport")) {
            Page<Order> orderPage = orderService.findNextWeekNotSoldInterImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("nonenullcountrynull")) {
            Page<Order> orderPage = orderService.findNextWeekNotSoldCountry(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("nonenullcountryimport")) {
            Page<Order> orderPage = orderService.findNextWeekNotSoldCountryImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else if (selection.equals("nonenullnullimport")) {
            Page<Order> orderPage = orderService.findNextWeekNotSoldImport(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }

        else {
            Page<Order> orderPage = orderService.findNextWeekNotSold(pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("logged", userSession.getUserEntity());
            model.addAttribute("radioSelect", rangeForm.getRadioSelect());
            model.addAttribute("checkSelectM", rangeForm.getCheckSelectM());
            model.addAttribute("checkSelectK", rangeForm.getCheckSelectK());
            model.addAttribute("checkSelectI", rangeForm.getCheckSelectI());
            return "order";
        }
    }

    @GetMapping("/naszeauta/tydzien/nastepny")
    public String getOrdersNextWeekMTW(@ModelAttribute RangeForm rangeForm,
                                     Model model,
                                     Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.findNextWeekMTW(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("drivers", orderService.getOurDrivers());
        model.addAttribute("driversFreeWeek", orderService.getDriversFreeNextWeek());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "import";

    }
    @PostMapping("/zlecenia/zakres")
    public String findOrdersBetweenDates(@ModelAttribute RangeForm rangeForm,
                                         Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String selection = rangeForm.getRadioSelect();
        if (selection.equals("allorders")) {
           List<Order> orderPage = orderService.getOrdersInRange(rangeForm.getDate1(), rangeForm.getDate2());
            model.addAttribute("orders", orderPage);
            model.addAttribute("totalPages", -1);
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("range1", rangeForm.getDate1());
            model.addAttribute("range2", rangeForm.getDate2());
            model.addAttribute("logged", userSession.getUserEntity());
            return "order";
        } else {
            List<Order> orderPage = orderService.getOrdersInRangeNotSold(rangeForm.getDate1(), rangeForm.getDate2());
            model.addAttribute("orders", orderPage);
            model.addAttribute("totalPages", -1);
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("range1", rangeForm.getDate1());
            model.addAttribute("range2", rangeForm.getDate2());
            model.addAttribute("logged", userSession.getUserEntity());
            return "order";
        }

    }

    @PostMapping("/naszeauta/zakres")
    public String findMTWOrdersBetweenDates(@ModelAttribute RangeForm rangeForm,
                                         Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
            List<Order> orderPage = orderService.findMTWOrdersInRange(rangeForm.getDate1(), rangeForm.getDate2());
            model.addAttribute("orders", orderPage);
            model.addAttribute("totalPages", -1);
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("range1", rangeForm.getDate1());
            model.addAttribute("range2", rangeForm.getDate2());
        model.addAttribute("logged", userSession.getUserEntity());
            return "import";

        }

    @GetMapping("/zlecenia/tura")
    public String findOrderNumber(@RequestParam String searchStr,
                                         Model model,
                                         Pageable pageable) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
            Page<Order> orderPage = orderService.findAllByOrderNumberContains(searchStr, pageable);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        model.addAttribute("radioSelect", "none");
          //  model.addAttribute("range1", rangeForm.getDate1());
          //  model.addAttribute("range2", rangeForm.getDate2());
            return "order";


    }


    @PostMapping("/zlecenia")
    public String createOrder(@ModelAttribute OrderForm orderForm,
                              Model model,
                              Pageable pageable) throws UnknownHostException {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String loggedUser = userSession.getUserEntity().getUserName();
        OrderService.ActionResponse actionResponse = orderService.saveOrder(orderForm, loggedUser);
        if (actionResponse == OrderService.ActionResponse.SUCCESS) {
            Page<Order> orderPage = orderService.getOrderById(pageable);
            model.addAttribute("info", actionResponse);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            // model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("orders", orderService.getOrderById(orderPage.getContent().get(0).getId()));
            model.addAttribute("logged", userSession.getUserEntity());
            return "order";

        }
        Page<Order> orderPage = orderService.getOrders(pageable);
        model.addAttribute("info", actionResponse);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "order";
    }

    @PostMapping("/zleceniaimport")
    public String createOrderImport(@ModelAttribute OrderForm orderForm,
                              Model model,
                              Pageable pageable) throws UnknownHostException {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String loggedUser = userSession.getUserEntity().getUserName();
        OrderService.ActionResponse actionResponse = orderService.saveOrderImport(orderForm, loggedUser);
        if (actionResponse == OrderService.ActionResponse.SUCCESS) {
            Page<Order> orderPage = orderService.getOrderById(pageable);
            model.addAttribute("info", actionResponse);
            model.addAttribute("page", orderPage);
            model.addAttribute("number", orderPage.getNumber());
            model.addAttribute("totalPages", orderPage.getTotalPages());
            model.addAttribute("totalElements", orderPage.getTotalElements());
            model.addAttribute("size", orderPage.getSize());
            // model.addAttribute("orders", orderPage.getContent());
            model.addAttribute("users", orderService.getUsers());
            model.addAttribute("freighters", orderService.getFreighters());
            model.addAttribute("orders", orderService.getOrderById(orderPage.getContent().get(0).getId()));
            model.addAttribute("logged", userSession.getUserEntity());
            return "order";

        }
        Page<Order> orderPage = orderService.getOrders(pageable);
        model.addAttribute("info", actionResponse);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "order";
    }

    @PostMapping("/zlecenia/ceny_niepotwierdzone")
    public String createOrder(Model model,
                              Pageable pageable) throws UnknownHostException {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Page<Order> orderPage = orderService.getNotconfirmedPrices(pageable);
        model.addAttribute("page", orderPage);
        model.addAttribute("number", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("size", orderPage.getSize());
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("logged", userSession.getUserEntity());
        return "order";
    }


    @GetMapping("/edycjazlecenie/{id}")
    public String edit(@PathVariable Long id,
                       Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        model.addAttribute("order", orderService.getOrderById(id));
        model.addAttribute("users", orderService.getUsers());
       model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("freightersasc", orderService.getFreightersSorted());
        model.addAttribute("factories", orderService.getFactories());
        model.addAttribute("drivers", orderService.getOurDrivers());
        model.addAttribute("orderForm", new OrderForm());
        model.addAttribute("logged", userSession.getUserEntity());
        return "edit";
    }



    @PostMapping("/edycjazlecenie/{id}")
    public String updateOrder(
            @PathVariable Long id,
            @ModelAttribute OrderForm orderForm, Model model) throws UnknownHostException {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String loggedUser = userSession.getUserEntity().getUserName();
        OrderService.ActionResponse actionResponse = orderService.updateOrder(id, orderForm, loggedUser,
            userSession.getUserEntity().getRole());
        model.addAttribute("logged", userSession.getUserEntity());
        model.addAttribute("info", actionResponse);
        model.addAttribute("order", orderService.getOrderById(id));
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("drivers", orderService.getOurDrivers());
        return "edit";
    }

    @GetMapping("/edycjaimport/{id}")
    public String editImport(@PathVariable Long id,
                             Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        model.addAttribute("order", orderService.getOrderById(id));
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("freightersasc", orderService.getFreightersSorted());
        model.addAttribute("factories", orderService.getFactories());
        model.addAttribute("drivers", orderService.getOurDrivers());
        model.addAttribute("orderForm", new OrderForm());
        model.addAttribute("logged", userSession.getUserEntity());
        return "editimport";
    }

    @PostMapping("/edycjaimport/{id}")
    public String updateImport(
            @PathVariable Long id,
            @ModelAttribute OrderForm orderForm, Model model) throws UnknownHostException {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        String loggedUser = userSession.getUserEntity().getUserName();
        OrderService.ActionResponse actionResponse = orderService.updateOrderImport(id, orderForm, loggedUser);
        model.addAttribute("logged", userSession.getUserEntity());
        model.addAttribute("info", actionResponse);
        model.addAttribute("order", orderService.getOrderById(id));
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("freighters", orderService.getFreighters());
        model.addAttribute("drivers", orderService.getOurDrivers());
        return "editimport";
    }

    @GetMapping("/raporty/wykresy")
    public String getCharts(@RequestParam(required = false) Integer months,
                            @RequestParam(required = false) String fromMonth,
                            @RequestParam(required = false) String toMonth,
                            Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }

        YearMonth currentMonth = YearMonth.from(LocalDate.now(ZoneId.of("Europe/Warsaw")));
        YearMonth endMonth = toMonth == null || toMonth.trim().isEmpty()
                ? currentMonth : YearMonth.parse(toMonth);
        YearMonth startMonth;
        Integer selectedMonths = months;

        if (months != null) {
            int boundedMonths = Math.max(1, Math.min(months, 60));
            selectedMonths = boundedMonths;
            endMonth = currentMonth;
            startMonth = endMonth.minusMonths(boundedMonths - 1L);
        } else {
            startMonth = fromMonth == null || fromMonth.trim().isEmpty()
                    ? endMonth.minusMonths(11) : YearMonth.parse(fromMonth);
            if (startMonth.isAfter(endMonth)) {
                YearMonth swap = startMonth;
                startMonth = endMonth;
                endMonth = swap;
            }
            if (ChronoUnit.MONTHS.between(startMonth, endMonth) >= 60) {
                startMonth = endMonth.minusMonths(59);
            }
            if ((fromMonth == null || fromMonth.trim().isEmpty())
                    && (toMonth == null || toMonth.trim().isEmpty())) {
                selectedMonths = 12;
            }
        }

        List<LocalDate> chartMonths = new ArrayList<>();
        List<Integer> fleetCounts = new ArrayList<>();
        List<Integer> soldCounts = new ArrayList<>();
        for (YearMonth month = startMonth; !month.isAfter(endMonth); month = month.plusMonths(1)) {
            List<Integer> counts = orderService.soldByMtwInCurrentMonth(month.atDay(1));
            chartMonths.add(month.atDay(1));
            soldCounts.add(counts.get(0));
            fleetCounts.add(counts.get(1));
        }

        LocalDate dateFrom = startMonth.atDay(1);
        LocalDate dateTo = endMonth.atEndOfMonth();
        Map<LocalDate, int[]> weeklyTotals = new HashMap<>();
        for (Object[] row : orderService.getWeeklySalesInRange(dateFrom, dateTo)) {
            LocalDate weekStartDate = LocalDate.parse((String) row[0]);
            weeklyTotals.put(weekStartDate, new int[]{
                    ((Number) row[1]).intValue(),
                    ((Number) row[2]).intValue(),
                    ((Number) row[3]).intValue(),
                    ((Number) row[4]).intValue()
            });
        }

        List<LocalDate> weekStarts = new ArrayList<>();
        List<String> weekLabels = new ArrayList<>();
        List<Integer> weeklyBega = new ArrayList<>();
        List<Integer> weeklyWojcik = new ArrayList<>();
        List<Integer> weeklyCountry = new ArrayList<>();
        List<Integer> weeklyOther = new ArrayList<>();
        LocalDate firstWeekStart = dateFrom.minusDays(dateFrom.getDayOfWeek().getValue() % 7);
        LocalDate weekStartDate = dateTo.minusDays(dateTo.getDayOfWeek().getValue() % 7);
        WeekFields sundayWeeks = WeekFields.SUNDAY_START;
        while (!weekStartDate.isBefore(firstWeekStart)) {
            int[] totals = weeklyTotals.getOrDefault(weekStartDate, new int[4]);
            weekStarts.add(weekStartDate);
            weekLabels.add(String.format("%d-W%02d",
                    weekStartDate.get(sundayWeeks.weekBasedYear()),
                    weekStartDate.get(sundayWeeks.weekOfWeekBasedYear())));
            weeklyBega.add(totals[0]);
            weeklyWojcik.add(totals[1]);
            weeklyCountry.add(totals[2]);
            weeklyOther.add(totals[3]);
            weekStartDate = weekStartDate.minusWeeks(1);
        }

        model.addAttribute("fromMonth", startMonth.toString());
        model.addAttribute("toMonth", endMonth.toString());
        model.addAttribute("selectedMonths", selectedMonths);
        model.addAttribute("chartMonths", chartMonths);
        model.addAttribute("fleetCounts", fleetCounts);
        model.addAttribute("soldCounts", soldCounts);
        model.addAttribute("weekStarts", weekStarts);
        model.addAttribute("weekLabels", weekLabels);
        model.addAttribute("weeklyBega", weeklyBega);
        model.addAttribute("weeklyWojcik", weeklyWojcik);
        model.addAttribute("weeklyCountry", weeklyCountry);
        model.addAttribute("weeklyOther", weeklyOther);
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("logged", userSession.getUserEntity());

        return "charts";
    }

    @GetMapping("/raporty/spedytorzy")
    public String getChartsSpedytors (   ReportForm reportForm,Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        model.addAttribute("userForm", reportForm);
        model.addAttribute("users", orderService.getUsers());
        model.addAttribute("logged", userSession.getUserEntity());
        return "charts2";
    }

    @PostMapping("/raporty/spedytorzy")
    public ResponseEntity<?> getOrdersInWeekSped(@ModelAttribute ReportForm reportForm) throws JRException, IOException {
        if (!userSession.isLogin()) {
            return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, "/").build();
        }
        LocalDate reportMonth = LocalDate.parse(reportForm.getLoadDate() + "-01", DateTimeFormatter.ISO_LOCAL_DATE);
        JasperPrint jasperPrint = orderService.getMonthRaportByPerson(reportMonth, reportForm.getPerson());

        if ("PDF".equalsIgnoreCase(reportForm.getReportFormat())) {
            byte[] pdf = JasperExportManager.exportReportToPdf(jasperPrint);
            String safePerson = reportForm.getPerson() == null
                    ? "report"
                    : reportForm.getPerson().replaceAll("[^A-Za-z0-9._-]", "_");
            String filename = "Agro_Truck_raport_miesieczny_" + safePerson + "_"
                    + reportMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")) + ".pdf";
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentLength(pdf.length)
                    .body(pdf);
        }

        if ("HTML".equalsIgnoreCase(reportForm.getReportFormat())) {
            StringWriter html = new StringWriter();
            HtmlExporter htmlExporter = new HtmlExporter(DefaultJasperReportsContext.getInstance());
            htmlExporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            htmlExporter.setExporterOutput(new SimpleHtmlExporterOutput(html));
            htmlExporter.exportReport();
            return ResponseEntity.ok()
                    .contentType(new MediaType("text", "html", java.nio.charset.StandardCharsets.UTF_8))
                    .body(html.toString());
        }
        return ResponseEntity.badRequest().build();
    }


    @GetMapping("/raporty/kierowcy")
    public String getChartsMonthDrivers (Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
        Date dt = new Date();

        List<List<Integer>> soldList = new LinkedList<>();
        for (int i = 0; i > -12; i--) {
            soldList.add(orderService.soldByMtwInCurrentMonth(LocalDate.from(dt.toInstant().atZone(ZoneId.of("UTC"))).plusMonths(i)));
        }
        List<Object> lst = soldList.stream()
                .flatMap(x -> x.stream())
                .collect(Collectors.toList());

        List<LocalDate> datyRok = new LinkedList<>();
        for (int i = 0; i > -12; i--) {
            datyRok.add(LocalDate.from(dt.toInstant().atZone(ZoneId.of("UTC"))).plusMonths(i));
        }
        model.addAttribute("sold", lst);
        model.addAttribute("dt", datyRok);

        Calendar cal = Calendar.getInstance();
        List<Integer> datyWeek = new LinkedList<>();
        for (int i = 0; i > -12; i--) {
            int week = cal.get(Calendar.WEEK_OF_YEAR)+i;
            if (week > 0){
                datyWeek.add(week);
            }
            if (week==0){
                datyWeek.add(53);
            }
            if (week<0){
                datyWeek.add(53+week);
            }

        }
        model.addAttribute("dtW", datyWeek);
        model.addAttribute("logged", userSession.getUserEntity());
        model.addAttribute("drivers", orderService.getOurDrivers());
       // model.addAttribute("range3",orderService.getMonthYear());
        return "charts3";
    }

    @PostMapping("/raporty/kierowcy")
    public String getOrdersMonthDrivers (@ModelAttribute
                                               RangeForm rangeForm, Integer person,
                                       Model model) {
        if (!userSession.isLogin()) {
            return "redirect:/";
        }
    /*    Date dt = new Date();
//////////// tworzenie listy
        List<List<Integer>> soldList = new LinkedList<>();
        for (int i = 0; i > -12; i--) {
            soldList.add(orderService.soldByMtwInCurrentMonth(LocalDate.from(dt.toInstant().atZone(ZoneId.of("UTC"))).plusMonths(i)));
        }
        List<Object> lst = soldList.stream()
                .flatMap(x -> x.stream())
                .collect(Collectors.toList());

        List<LocalDate> datyRok = new LinkedList<>();
        for (int i = 0; i > -12; i--) {
            datyRok.add(LocalDate.from(dt.toInstant().atZone(ZoneId.of("UTC"))).plusMonths(i));
        }

        Calendar cal = Calendar.getInstance();
        List<Integer> datyWeek = new LinkedList<>();
        for (int i = 0; i > -12; i--) {
            int week = cal.get(Calendar.WEEK_OF_YEAR)+i;
            if (week > 0){
                datyWeek.add(week);
            }
            if (week==0){
                datyWeek.add(53);
            }
            if (week<0){
                datyWeek.add(53+week);
            }

        }
        model.addAttribute("dtW", datyWeek);
        model.addAttribute("sold", lst);
        model.addAttribute("dt", datyRok);*/


        if (person > 0) {
            model.addAttribute("orders", orderService.getMonthRaportByDriver(rangeForm.getDate1(),rangeForm.getDate2(), person));
        }else{
            model.addAttribute("orders", orderService.getMonthRaportByallDrivers(rangeForm.getDate1(),rangeForm.getDate2()));
        }
        model.addAttribute("drivers", orderService.getOurDrivers());
     //   model.addAttribute("range3",orderService.getMonthYear());
        model.addAttribute("logged", userSession.getUserEntity());

        return "charts3";
    }

    @PostMapping("/oferta")
    public ResponseEntity<?> getOfert() throws JRException, IOException {
        if (!userSession.isLogin()) {
            return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, "/").build();
        }
        byte[] docx = orderService.getOfert();
        String filename = "Agro_Truck_oferta_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".docx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentLength(docx.length)
                .body(docx);
    }

}
