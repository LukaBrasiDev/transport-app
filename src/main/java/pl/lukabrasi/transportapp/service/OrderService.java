package pl.lukabrasi.transportapp.service;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.export.ooxml.JRDocxExporter;
import net.sf.jasperreports.export.Exporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lukabrasi.transportapp.auth.repositories.UserRepository;
import pl.lukabrasi.transportapp.dto.DatabaseChangeEvent;
import pl.lukabrasi.transportapp.dto.ReportMonthPerson;
import pl.lukabrasi.transportapp.form.*;
import pl.lukabrasi.transportapp.model.*;
import pl.lukabrasi.transportapp.repository.*;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.net.UnknownHostException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static java.util.stream.Collectors.toList;
import java.math.BigDecimal;

@Service
public class OrderService {

    private static final String PRICE_AMOUNT_PATTERN = "(?:\\d{1,3}(?:[\\s\\u00A0]\\d{3})+|\\d+)(?:[,.]\\d{1,2})?";
    private static final Pattern PRICE_RANGE_PATTERN = Pattern.compile(
        "^\\s*(" + PRICE_AMOUNT_PATTERN + ")\\s*[-–]\\s*(" + PRICE_AMOUNT_PATTERN
            + ")\\s*(?:max\\.?\\s*)?(?:€|EUR)?\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PRICE_SINGLE_PATTERN = Pattern.compile(
        "^\\s*(?:max\\.?\\s*)?(" + PRICE_AMOUNT_PATTERN
            + ")(?:\\s*max\\.?)?\\s*(?:€|EUR)?\\s*$", Pattern.CASE_INSENSITIVE);

    final OrderRepository orderRepository;
    final UserRepository userRepository;
    final FreighterRepository freighterRepository;
    final FactoryRepository factoryRepository;
    final BanRepository banRepository;
    final OurDriverRepository ourDriverRepository;
    final FreighterBaseRepository freighterBaseRepository;

    @Autowired
    public OrderService(OrderRepository orderRepository, UserRepository userRepository, FreighterRepository freighterRepository, FactoryRepository factoryRepository, BanRepository banRepository, OurDriverRepository ourDriverRepository, FreighterBaseRepository ourFreighterBaseRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.freighterRepository = freighterRepository;
        this.factoryRepository = factoryRepository;
        this.banRepository = banRepository;
        this.ourDriverRepository = ourDriverRepository;
        this.freighterBaseRepository = ourFreighterBaseRepository;
    }

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void backfillPriceBreakdown() {
        orderRepository.backfillPriceBreakdown();
    }

    private void setPriceBreakdown(Order order, OrderForm orderForm) {
        BigDecimal basePrice = orderForm.getBasePrice() == null ? BigDecimal.ZERO : orderForm.getBasePrice();
        BigDecimal fuelSurcharge = orderForm.getFuelSurcharge() == null
                ? BigDecimal.ZERO : orderForm.getFuelSurcharge();
        BigDecimal seasonalSurcharge = orderForm.getSeasonalSurcharge() == null
                ? BigDecimal.ZERO : orderForm.getSeasonalSurcharge();

        order.setBasePrice(basePrice);
        order.setFuelSurcharge(fuelSurcharge);
        order.setSeasonalSurcharge(seasonalSurcharge);
        order.setPrice(basePrice.add(fuelSurcharge).add(seasonalSurcharge));
    }

    private ActionResponse validateFreighterPrice(OrderForm orderForm) {
        BigDecimal freighterPrice = orderForm.getFreighterPrice();
        if (freighterPrice == null) {
            return null;
        }

        BigDecimal expectedPrice = parseExpectedPrice(orderForm.getPriceExpected());
        if (expectedPrice == null) {
            return ActionResponse.PRICE_EXPECTED_INVALID;
        }

        return freighterPrice.compareTo(expectedPrice) > 0
                ? ActionResponse.FREIGHTER_PRICE_TOO_HIGH
                : null;
    }

    private BigDecimal parseExpectedPrice(String value) {
        if (value == null) {
            return null;
        }

        Matcher rangeMatcher = PRICE_RANGE_PATTERN.matcher(value);
        if (rangeMatcher.matches()) {
            BigDecimal firstAmount = parsePriceAmount(rangeMatcher.group(1));
            BigDecimal secondAmount = parsePriceAmount(rangeMatcher.group(2));
            return firstAmount.min(secondAmount);
        }

        Matcher singleMatcher = PRICE_SINGLE_PATTERN.matcher(value);
        return singleMatcher.matches() ? parsePriceAmount(singleMatcher.group(1)) : null;
    }

    private BigDecimal parsePriceAmount(String value) {
        return new BigDecimal(value.replaceAll("[\\s\\u00A0]", "").replace(',', '.'));
    }


    public enum ActionResponse {
        SUCCESS,
        ERROR,
        DUPLICAT,
        EDIT,
        PRICE_EXPECTED_FORBIDDEN,
        PRICE_EXPECTED_INVALID,
        FREIGHTER_PRICE_TOO_HIGH,
        NOFACTORY,
        ZAKAZOK,
        ZAKAZNOK,
        OK
    }

    public Page<Order> getOrders(Pageable pageable) {

        return orderRepository.findAllByOrderByLoadDateDescLoadingCityAsc(pageable);
    }

    public Page<Order> getNotconfirmedPrices(Pageable pageable) {

        return orderRepository.findNotConfirmedPrices(pageable);
    }

    public Page<Order> getOrderById(Pageable pageable) {

        return orderRepository.findAllByOrderByIdDesc(pageable);
    }

    public Page<Order> findCurrentWeekNotSold(Pageable pageable) {
        return orderRepository.findCurrentWeekNotSold(pageable);
    }

    public Page<Order> findCurrentWeekNotSoldInter(Pageable pageable) {
        return orderRepository.findCurrentWeekNotSoldInter(pageable);
    }

    public Page<Order> findCurrentWeekNotSoldInterImport(Pageable pageable) {
        return orderRepository.findCurrentWeekNotSoldInterImport(pageable);
    }

    public Page<Order> findCurrentWeekNotSoldCountry(Pageable pageable) {
        return orderRepository.findCurrentWeekNotSoldCountry(pageable);
    }

    public Page<Order> findCurrentWeekNotSoldCountryImport(Pageable pageable) {
        return orderRepository.findCurrentWeekNotSoldCountryImport(pageable);
    }

    public Page<Order> findCurrentWeekNotSoldImport(Pageable pageable) {
        return orderRepository.findCurrentWeekNotSoldImport(pageable);
    }

    public Page<Order> findCurrentWeekAll(Pageable pageable) {

        return orderRepository.findCurrentWeekAll(pageable);
    }

    public Page<Order> findCurrentWeekAllInter(Pageable pageable) {

        return orderRepository.findCurrentWeekAllInter(pageable);
    }

    public Page<Order> findCurrentWeekAllInterImport(Pageable pageable) {

        return orderRepository.findCurrentWeekAllInterImport(pageable);
    }

    public Page<Order> findCurrentWeekAllCountry(Pageable pageable) {

        return orderRepository.findCurrentWeekAllCountry(pageable);
    }

    public Page<Order> findCurrentWeekAllCountryImport(Pageable pageable) {

        return orderRepository.findCurrentWeekAllCountryImport(pageable);
    }

    public Page<Order> findCurrentWeekAllImport(Pageable pageable) {

        return orderRepository.findCurrentWeekAllImport(pageable);
    }

    public Page<Order> findCurrentWeekMTW(Pageable pageable) {

        return orderRepository.findCurrentWeekMTW(pageable);
    }

    public Page<Order> findCurrentWeekMTWempty(Pageable pageable) {

        return orderRepository.findCurrentWeekMTWempty(pageable);
    }

    public Page<Order> find2PreviousWeekMTW(Pageable pageable) {

        return orderRepository.find2PreviousWeekMTW(pageable);
    }

    public Page<Order> find3PreviousWeekMTW(Pageable pageable) {

        return orderRepository.find3PreviousWeekMTW(pageable);
    }


    public Page<Order> findPreviousWeekMTW(Pageable pageable) {

        return orderRepository.findPreviousWeekMTW(pageable);
    }

    public Page<Order> findNextWeekMTW(Pageable pageable) {

        return orderRepository.findNextWeekMTW(pageable);
    }


    public Page<Order> findPreviousWeekNotSold(Pageable pageable) {
        return orderRepository.findPreviousWeekNotSold(pageable);
    }

    public Page<Order> findPreviousWeekNotSoldInter(Pageable pageable) {
        return orderRepository.findPreviousWeekNotSoldInter(pageable);
    }

    public Page<Order> findPreviousWeekNotSoldInterImport(Pageable pageable) {
        return orderRepository.findPreviousWeekNotSoldInterImport(pageable);
    }

    public Page<Order> findPreviousWeekNotSoldCountry(Pageable pageable) {
        return orderRepository.findPreviousWeekNotSoldCountry(pageable);
    }

    public Page<Order> findPreviousWeekNotSoldCountryImport(Pageable pageable) {
        return orderRepository.findPreviousWeekNotSoldCountryImport(pageable);
    }

    public Page<Order> findPreviousWeekNotSoldImport(Pageable pageable) {
        return orderRepository.findPreviousWeekNotSoldImport(pageable);
    }

    public Page<Order> findPreviousWeekAll(Pageable pageable) {

        return orderRepository.findPreviousWeekAll(pageable);
    }

    public Page<Order> findPreviousWeekAllInter(Pageable pageable) {

        return orderRepository.findPreviousWeekAllInter(pageable);
    }

    public Page<Order> findPreviousWeekAllInterImport(Pageable pageable) {

        return orderRepository.findPreviousWeekAllInterImport(pageable);
    }

    public Page<Order> findPreviousWeekAllCountry(Pageable pageable) {

        return orderRepository.findPreviousWeekAllCountry(pageable);
    }

    public Page<Order> findPreviousWeekAllCountryImport(Pageable pageable) {

        return orderRepository.findPreviousWeekAllCountryImport(pageable);
    }

    public Page<Order> findPreviousWeekAllImport(Pageable pageable) {

        return orderRepository.findPreviousWeekAllImport(pageable);
    }

    public Page<Order> findNextWeekNotSold(Pageable pageable) {
        return orderRepository.findNextWeekNotSold(pageable);
    }

    public Page<Order> findNextWeekNotSoldInter(Pageable pageable) {
        return orderRepository.findNextWeekNotSoldInter(pageable);
    }

    public Page<Order> findNextWeekNotSoldInterImport(Pageable pageable) {
        return orderRepository.findNextWeekNotSoldInterImport(pageable);
    }

    public Page<Order> findNextWeekNotSoldCountry(Pageable pageable) {
        return orderRepository.findNextWeekNotSoldCountry(pageable);
    }

    public Page<Order> findNextWeekNotSoldCountryImport(Pageable pageable) {
        return orderRepository.findNextWeekNotSoldCountryImport(pageable);
    }

    public Page<Order> findNextWeekNotSoldImport(Pageable pageable) {
        return orderRepository.findNextWeekNotSoldImport(pageable);
    }

    public Page<Order> findNextWeekAll(Pageable pageable) {

        return orderRepository.findNextWeekAll(pageable);
    }

    public Page<Order> findNextWeekAllInter(Pageable pageable) {

        return orderRepository.findNextWeekAllInter(pageable);
    }

    public Page<Order> findNextWeekAllInterImport(Pageable pageable) {

        return orderRepository.findNextWeekAllInterImport(pageable);
    }

    public Page<Order> findNextWeekAllCountry(Pageable pageable) {

        return orderRepository.findNextWeekAllCountry(pageable);
    }

    public Page<Order> findNextWeekAllCountryImport(Pageable pageable) {

        return orderRepository.findNextWeekAllCountryImport(pageable);
    }

    public Page<Order> findNextWeekAllImport(Pageable pageable) {

        return orderRepository.findNextWeekAllImport(pageable);
    }

    public List<Order> getOrdersInRange(LocalDate date1, LocalDate date2) {

        return orderRepository.findByLoadDateBetweenOrderByLoadDateAscLoadingCityAsc(date1, date2);
    }

    public List<Order> findMTWOrdersInRange(LocalDate date1, LocalDate date2) {

        return orderRepository.findMTWOrdersInRange(date1, date2);
    }

    public List<Order> getOrdersInRangeNotSold(LocalDate date1, LocalDate date2) {

        return orderRepository.findNotSoldOrdersInRange(date1, date2);
    }

    public Page<Order> findAllByOrderNumberContains(String searchStr, Pageable pageable) {

        return orderRepository.findAllByOrderNumberContainsOrderByLoadDateAscLoadingCityAsc(searchStr, pageable);
    }

    public Page<Order> findAllMTW(Pageable pageable) {
        return orderRepository.findAllMTW(pageable);
    }

    public List<Factory> getFactories() {
        return factoryRepository.findAll();
    }

    public List<User> getUsers() {
        return userRepository.finadAllUsers();
    }


    public List<OurDriver> getOurDrivers() {
        return ourDriverRepository.findAllByOrderByDriverSurnameAscAndActiveDesc();
    }

    public List<OurDriver> getActiveOurDrivers() {
        return ourDriverRepository.findByActiveTrueOrderByDriverSurnameAsc();
    }

    public List<Freighter> getFreighters() {
        return freighterRepository.findAll();
    }

    public List<Freighter> getFreightersSorted() {
        return freighterRepository.findAllByOrderByFreighterNameAsc();
    }

    public Order getOrderById(Long id) {
        Optional<Order> optionalOrder = orderRepository.findById(id);
        if (optionalOrder.isPresent()) {
            return optionalOrder.get();
        }
        return null;
    }

    public Factory getFactoryById(Long id) {
        Optional<Factory> optionalFactory = factoryRepository.findById(id);
        if (optionalFactory.isPresent()) {
            return optionalFactory.get();
        }
        return null;
    }

    public Freighter getFreighterById(Long id) {
        Optional<Freighter> optionalFreighter = freighterRepository.findById(id);
        if (optionalFreighter.isPresent()) {
            return optionalFreighter.get();
        }
        return null;
    }

    public User getUserById(Long id) {
        Optional<User> optionalUser = userRepository.findById(id);
        if (optionalUser.isPresent()) {
            return optionalUser.get();
        }
        return null;
    }

    public OurDriver getOurDriverById(Long id) {
        Optional<OurDriver> optionalOurDriver = ourDriverRepository.findById(id);
        if (optionalOurDriver.isPresent()) {
            return optionalOurDriver.get();
        }
        return null;
    }
    @Transactional
    public ActionResponse saveOrder(OrderForm orderForm, String loggedUser) throws UnknownHostException {
        ActionResponse priceValidation = validateFreighterPrice(orderForm);
        if (priceValidation != null) {
            return priceValidation;
        }

        Order orderNew = new Order();
        String orderNb = orderForm.getOrderNumber()
                .toUpperCase()
                .trim()
                .replace(" ", "");
        if (orderRepository.existsByOrderNumber(orderNb)) {
            return ActionResponse.DUPLICAT;
        }
        orderNew.setLoadDate(orderForm.getLoadDate());
        orderNew.setOrderNumber(orderNb);
        // sprawdanie czy order number ma minimum 3 znaki
        String orderPrefix = orderNb;
        if (orderPrefix.length() >= 3) {
            orderPrefix = orderPrefix.substring(0, 3);
        } else {
            return ActionResponse.ERROR;
        }
        // sprawdzenie czy istnieje prefix fabryki dla podanego order number
        Optional<Factory> cityPrefix = factoryRepository.findFactoryByPrefixContains(orderPrefix);
        if (cityPrefix.isPresent()) {
            orderNew.setFactory(cityPrefix.get());
            orderNew.setLoadingCity(cityPrefix.get().getFactoryCity());
        } else {
            return ActionResponse.NOFACTORY;
        }
        // splitowanie kodów po przecinku do linked listy
        List<String> codes = new LinkedList<>();
        String[] stringCodes = Arrays.asList(orderForm.getCityCodes().split("[,]")).stream().filter(str -> !str.trim().isEmpty()).collect(toList()).toArray(new String[0]);
        for (int i = 0; i < stringCodes.length; i++) {
            codes.add(stringCodes[i]);
        }
        orderNew.setCityCodes(codes.toString()
                .replace("[", "")  //remove the right bracket
                .replace("]", "")  //remove the left bracket
                .replace(" ", "")
                .replaceAll("\\s{2,}", "")
                .replace(",", ", ")
                //.replaceAll("[^\\x00-\\x7F]", "")
                .trim());
        //orderNew.setOurNumber(orderForm.getOurNumber());
        orderNew.setComment(orderForm.getComment());
        orderNew.setKilometers(orderForm.getKilometers());
        orderNew.setPriceExpected(orderForm.getPriceExpected());
        setPriceBreakdown(orderNew, orderForm);
        orderNew.setPriceConfirmed(orderForm.getPriceConfirmed());
        orderNew.setFreighterPrice(orderForm.getFreighterPrice());
        orderNew.setUser(orderForm.getUser());
        orderNew.setQueryTime(LocalDateTime.now());
//pobieranie adresu ip
        //         InetAddress inetAddress = InetAddress.getLocalHost();
        // String username = System.getProperty("user.name" ).toString();
//String ipAddress = inetAddress.toString();
        //orderNew.setIpaddress(System.getProperty("user.name" ));

        // update adresu ip
        //  String remoteAddress = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
        //       .getRequest().getRemoteAddr();
        orderNew.setIpaddress(loggedUser);

        orderRepository.save(orderNew);
        eventPublisher.publishEvent(new DatabaseChangeEvent("Tura nr " + orderNb +" została DODANA przez " + loggedUser));
        return ActionResponse.SUCCESS;
    }

    @Transactional
    public ActionResponse saveOrderImport(OrderForm orderForm, String loggedUser) throws UnknownHostException {
        ActionResponse priceValidation = validateFreighterPrice(orderForm);
        if (priceValidation != null) {
            return priceValidation;
        }

        Order orderNew = new Order();
        String orderNb = orderForm.getOrderNumber()
                .toUpperCase()
                .trim()
                .replace(" ", "");
        if (orderRepository.existsByOrderNumber(orderNb)) {
            return ActionResponse.DUPLICAT;
        }
        orderNew.setLoadDate(orderForm.getLoadDate());
        orderNew.setOrderNumber(orderNb);
        // sprawdanie czy order number ma minimum 3 znaki
        String orderPrefix = orderNb;
        if (orderPrefix.length() >= 3) {
            orderPrefix = orderPrefix.substring(0, 3);
        } else {
            return ActionResponse.ERROR;
        }
        // sprawdzenie czy istnieje prefix fabryki dla podanego order number
        Optional<Factory> cityPrefix = factoryRepository.findFactoryByPrefixContains(orderPrefix);
        if (cityPrefix.isPresent()) {
            orderNew.setFactory(cityPrefix.get());
            orderNew.setLoadingCity(orderForm.getLoadingCity());
        } else {
            return ActionResponse.NOFACTORY;
        }
        // splitowanie kodów po przecinku do linked listy
        //List<String> codes = new LinkedList<>();
       // String[] stringCodes = Arrays.asList(orderForm.getCityCodes().split("[,]")).stream().filter(str -> !str.trim().isEmpty()).collect(toList()).toArray(new String[0]);
       // for (int i = 0; i < stringCodes.length; i++) {
       //     codes.add(stringCodes[i]);
       // }
        orderNew.setCityCodes(cityPrefix.get().getFactoryCity());
        //orderNew.setOurNumber(orderForm.getOurNumber());
        orderNew.setIsImport(true);
        orderNew.setComment(orderForm.getComment());
        orderNew.setKilometers(orderForm.getKilometers());
        orderNew.setKilometersImp(orderForm.getKilometersImp());
        orderNew.setPriceExpected(orderForm.getPriceExpected());
        setPriceBreakdown(orderNew, orderForm);
        orderNew.setPriceConfirmed(orderForm.getPriceConfirmed());
        orderNew.setFreighterPrice(orderForm.getFreighterPrice());
        orderNew.setUser(orderForm.getUser());
        orderNew.setQueryTime(LocalDateTime.now());
//pobieranie adresu ip
        //         InetAddress inetAddress = InetAddress.getLocalHost();
        // String username = System.getProperty("user.name" ).toString();
//String ipAddress = inetAddress.toString();
        //orderNew.setIpaddress(System.getProperty("user.name" ));

        // update adresu ip
        //  String remoteAddress = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
        //       .getRequest().getRemoteAddr();
        orderNew.setIpaddress(loggedUser);

        orderRepository.save(orderNew);
        eventPublisher.publishEvent(new DatabaseChangeEvent("Import nr " + orderNb +" został DODANY przez " + loggedUser));
        return ActionResponse.SUCCESS;
    }


    public void saveFactory(FactoryForm factoryForm) {
        Factory factoryNew = new Factory();
        factoryNew.setPrefix(factoryForm.getPrefix());
        factoryNew.setFactoryName(factoryForm.getFactoryName());
        factoryNew.setFactoryCity(factoryForm.getFactoryCity().toUpperCase());
        factoryNew.setFactoryAddress(factoryForm.getFactoryAddress());
        factoryNew.setFactoryContact(factoryForm.getFactoryContact());
        factoryNew.setFactoryInfo(factoryForm.getFactoryInfo());
        factoryNew.setFactoryGroup(factoryForm.getFactoryGroup());
        if (!factoryForm.getFactoryCity().isEmpty()) {
            factoryRepository.save(factoryNew);
        }
    }

    public ActionResponse saveFreighter(FreighterForm freighterForm) {
        Freighter freighterNew = new Freighter();
        freighterNew.setFreighterEmail(freighterForm.getFreighterEmail());
        freighterNew.setFreighterInfo(freighterForm.getFreighterInfo());
        freighterNew.setFreighterName(freighterForm.getFreighterName());
        freighterNew.setFreighterPerson(freighterForm.getFreighterPerson());
        freighterNew.setFreighterPhone(freighterForm.getFreighterPhone());
        if (freighterRepository.findFreighterByFreighterName(freighterNew.getFreighterName()).isPresent()) {
            return ActionResponse.DUPLICAT;
        }
        if (freighterForm.getFreighterName().isEmpty()) {
            return ActionResponse.ERROR;

        }
        freighterRepository.save(freighterNew);
        return ActionResponse.SUCCESS;
    }

    public ActionResponse saveUser(UserForm userForm) {
        User userNew = new User();
        if (userRepository.existsByUserName(userForm.getUserName())) {
            return ActionResponse.ERROR;
        }
        userNew.setUserName(userForm.getUserName());
        userNew.setEmail(userForm.getEmail());
        userNew.setTelephone(userForm.getTelephone());
        // userNew.setPassword(userForm.getFreighterPerson());
        userNew.setActive(true);
        if (!userForm.getUserName().isEmpty()) {
            userRepository.save(userNew);
            return ActionResponse.SUCCESS;
        }
        return ActionResponse.ERROR;
    }

    public ActionResponse saveOurDriver(OurDriverForm ourDriverForm) {
        OurDriver ourDriverNew = new OurDriver();
        ourDriverNew.setDriverName(ourDriverForm.getDriverName());
        ourDriverNew.setDriverSurname(ourDriverForm.getDriverSurname());
        ourDriverNew.setDriverCar(ourDriverForm.getDriverCar());
        ourDriverNew.setDriverSemitrailer(ourDriverForm.getDriverSemitrailer());
        ourDriverNew.setInfo(ourDriverForm.getInfo());
        ourDriverNew.setUser(ourDriverForm.getUser());
        if (ourDriverRepository.existsByDriverNameAndDriverSurname(ourDriverNew.getDriverName(), ourDriverNew.getDriverSurname())) {
            return ActionResponse.DUPLICAT;
        }
        ourDriverNew.setActive(true);
        if (ourDriverForm.getDriverSurname().isEmpty() &&
                ourDriverForm.getDriverName().isEmpty()) {
            return ActionResponse.ERROR;
        }
        ourDriverRepository.save(ourDriverNew);
        return ActionResponse.SUCCESS;
    }
    @Transactional
    public ActionResponse updateOrder(Long id, OrderForm orderForm, String loggedUser, String role) throws UnknownHostException {
        Optional<Order> optionalOrder = orderRepository.findById(id);
        if (!optionalOrder.isPresent()) {
            return ActionResponse.ERROR;
        }
        String savedExpectedPrice = optionalOrder.get().getPriceExpected();
        if (!"3".equals(role) && savedExpectedPrice != null && !savedExpectedPrice.trim().isEmpty()
                && !Objects.equals(savedExpectedPrice, orderForm.getPriceExpected())) {
            return ActionResponse.PRICE_EXPECTED_FORBIDDEN;
        }

        ActionResponse priceValidation = validateFreighterPrice(orderForm);
        if (priceValidation != null) {
            return priceValidation;
        }

        String namePrzewoznika = orderForm.getFreighter() == null ? "" : orderForm.getFreighter().trim();
        String normalizedFreighterName = namePrzewoznika.toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
        boolean companyFreighter = normalizedFreighterName.equals("MTW")
                || normalizedFreighterName.startsWith("AGROTRUCK");

        if (!companyFreighter && ((namePrzewoznika.isEmpty() && orderForm.getUser() != null
                && !"STORNO".equals(orderForm.getUser().getUserName()))
                || (!namePrzewoznika.isEmpty() && orderForm.getUser() == null))) {
            return ActionResponse.ERROR;
        }

        optionalOrder.get().setOrderNumber(orderForm.getOrderNumber());

        String orderPrefix = orderForm.getOrderNumber();
        if (orderPrefix.length() >= 3) {
            orderPrefix = orderPrefix.substring(0, 3);
            // sprawdzenie czy istnieje prefix fabryki dla podanego order number
            Optional<Factory> cityPrefix = factoryRepository.findFactoryByPrefixContains(orderPrefix);
            //uzupelnianie fabryki na podstawie prefixu tury
            if (cityPrefix.isPresent()) {
                optionalOrder.get().setFactory(cityPrefix.get());
            }
            //uzupelnianie zaladunku jezeli jest pusty miastem fabryki z tury
            if (cityPrefix.isPresent() && optionalOrder.get().getLoadingCity() == null) {
                optionalOrder.get().setLoadingCity(cityPrefix.get().getFactoryCity());
            } else {
                //tura inna niz z factory - nadpisz miasto
                optionalOrder.get().setLoadingCity(orderForm.getLoadingCity());
            }
        } else {
            //brak tury
            optionalOrder.get().setLoadingCity(orderForm.getLoadingCity());
        }

        optionalOrder.get().setLoadDate(orderForm.getLoadDate());
        //update kodow - splitowanie stringa do linked listy
        List<String> codes = new LinkedList<>();
        String[] stringCodes = Arrays.asList(orderForm.getCityCodes().split("[,]")).stream().filter(str -> !str.trim().isEmpty()).collect(toList()).toArray(new String[0]);
        for (int i = 0; i < stringCodes.length; i++) {
            codes.add(stringCodes[i]);
        }
        optionalOrder.get().setCityCodes(codes.toString()
                .replace("[", "")  //remove the right bracket
                .replace("]", "")  //remove the left bracket
                .replace(" ", "")
                .replaceAll("\\s{2,}", "")
                .replace(",", ", ")
                // .replaceAll("[^\\x00-\\x7F]", "")
                .trim());
        if (!orderForm.getOurNumber().isEmpty()) {
            optionalOrder.get().setOurNumber(orderForm.getOurNumber());
        }
        optionalOrder.get().setComment(orderForm.getComment());
        optionalOrder.get().setKilometers(orderForm.getKilometers());
        optionalOrder.get().setPriceExpected(orderForm.getPriceExpected());
        setPriceBreakdown(optionalOrder.get(), orderForm);
        if (orderForm.getBasePrice() != null || orderForm.getFuelSurcharge() != null
            || orderForm.getSeasonalSurcharge() != null) {
            optionalOrder.get().setPriceConfirmed(orderForm.getPriceConfirmed());
        }
        optionalOrder.get().setLoadHour(orderForm.getLoadHour());
        optionalOrder.get().setFreighterPrice(orderForm.getFreighterPrice());


        //tak bylo:  optionalOrder.get().setFreighter(orderForm.getFreighter());


        //sprawdzam czytaki przewoznik istnieje w bazie danych
        Optional<Freighter> freighterOptional = freighterRepository.findFreighterByFreighterName(namePrzewoznika);


        //jezeli przewoznik nie istnieje w bazie to zapisuje go do bazy jako nowy
        if (!freighterOptional.isPresent()) {
            //  contactOptional.get().getTags().add(tagRepository.save(new Tag(t)));
            Freighter freighterNew = new Freighter();
            freighterNew.setFreighterName(namePrzewoznika);
            freighterRepository.save(freighterNew);
            optionalOrder.get().setFreighter(freighterNew);
            //jezeli tag istnieje w bazie to tylko dodaje go do kontaktu
        } else {
            // contactOptional.get().getTags().add(tagOptional.get());
            optionalOrder.get().setFreighter(freighterRepository.findByFreighterName(namePrzewoznika));
        }
        optionalOrder.get().setDriver(orderForm.getDriver());
        optionalOrder.get().setUser(companyFreighter ? getOrCreateNaszeAutoUser() : orderForm.getUser());
        // Keep driver assignments for both carriers in the company fleet.
        if (!companyFreighter) {
            optionalOrder.get().setDriver(null);
        }

        optionalOrder.get().setQueryTime(LocalDateTime.now());
        // update adresu ip
        //String remoteAddress = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
        //          .getRequest().getRemoteAddr();
        //  optionalOrder.get().setIpaddress(remoteAddress);

        //update kto ostatni zmodyfikował
        //UserSession loggedUser = new UserSession();
        // loggedUser.getUserEntity().setUserName();
        optionalOrder.get().setIpaddress(loggedUser);

        orderRepository.save(optionalOrder.get());
        eventPublisher.publishEvent(new DatabaseChangeEvent("Tura nr " + orderForm.getOrderNumber() +" została zmieniona przez " + loggedUser));
        return ActionResponse.EDIT;
    }

    private User getOrCreateNaszeAutoUser() {
        return userRepository.findByUserName("Nasze Auto").orElseGet(() -> {
            User user = new User();
            user.setUserName("Nasze Auto");
            user.setActive(false);
            user.setRole("0");
            return userRepository.save(user);
        });
    }

    @Transactional
    public ActionResponse updateOrderImport(Long id, OrderForm orderForm, String loggedUser) throws UnknownHostException {

        Optional<Order> optionalOrder = orderRepository.findById(id);

        if (orderForm.getDriver() != null) {
            optionalOrder.get().setDriver(orderForm.getDriver());
        }
        //import
        if (orderForm.getDocDateExp() != null) {
            optionalOrder.get().setDocDateExp(orderForm.getDocDateExp());
        }
        if (orderForm.getExportEnd() != null) {
            optionalOrder.get().setExportEnd(orderForm.getExportEnd());
        }
        if (orderForm.getLoadingCityImp() != null) {
            optionalOrder.get().setLoadingCityImp(orderForm.getLoadingCityImp().trim());
        }
        if (orderForm.getKilometersImp() != null) {
            optionalOrder.get().setKilometersImp(orderForm.getKilometersImp());
        }
        if (orderForm.getCityCodesImp() != null) {
            optionalOrder.get().setCityCodesImp(orderForm.getCityCodesImp());
        }
        if (orderForm.getCabotage() != null) {
            optionalOrder.get().setCabotage(orderForm.getCabotage());
        }
        if (orderForm.getCabotageKilometers() != null) {
            optionalOrder.get().setCabotageKilometers(orderForm.getCabotageKilometers());
        }
        if (orderForm.getDocDateImp() != null) {
            optionalOrder.get().setDocDateImp(orderForm.getDocDateImp());
        }
        if (orderForm.getNextLoadingCityImp() != null) {
            optionalOrder.get().setNextLoadingCityImp(orderForm.getNextLoadingCityImp());
        }
        if (orderForm.getPriceImp() != null) {
            optionalOrder.get().setPriceImp(orderForm.getPriceImp());
        }
        if (orderForm.getUserImp() != null) {
            optionalOrder.get().setUserImp(orderForm.getUserImp());
        }

        optionalOrder.get().setQueryTimeImp(LocalDateTime.now());
        // update adresu ip
        //   String remoteAddress = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
        //         .getRequest().getRemoteAddr();
        optionalOrder.get().setIpaddressImp(loggedUser);

        orderRepository.save(optionalOrder.get());
        eventPublisher.publishEvent(new DatabaseChangeEvent("Import nr " + optionalOrder.get().getOrderNumber() +" został zmieniony przez " + loggedUser));

        return ActionResponse.EDIT;
    }


    public void updateFactory(Long id, FactoryForm factoryForm) {

        Optional<Factory> optionalFactory = factoryRepository.findById(id);
        optionalFactory.get().setPrefix(factoryForm.getPrefix());
        optionalFactory.get().setFactoryName(factoryForm.getFactoryName());
        optionalFactory.get().setFactoryCity(factoryForm.getFactoryCity());
        optionalFactory.get().setFactoryAddress(factoryForm.getFactoryAddress());
        optionalFactory.get().setFactoryContact(factoryForm.getFactoryContact());
        optionalFactory.get().setFactoryInfo(factoryForm.getFactoryInfo());
        optionalFactory.get().setFactoryGroup(factoryForm.getFactoryGroup());
        factoryRepository.save(optionalFactory.get());
    }

    public void updateFreighter(Long id, FreighterForm freighterForm) {

        Optional<Freighter> optionalFreighter = freighterRepository.findById(id);
        optionalFreighter.get().setFreighterEmail(freighterForm.getFreighterEmail());
        optionalFreighter.get().setFreighterInfo(freighterForm.getFreighterInfo());
        optionalFreighter.get().setFreighterName(freighterForm.getFreighterName());
        optionalFreighter.get().setFreighterPerson(freighterForm.getFreighterPerson());
        optionalFreighter.get().setFreighterPhone(freighterForm.getFreighterPhone());

        freighterRepository.save(optionalFreighter.get());
    }


    public void updateOurDriver(Long id, OurDriverForm ourDriverForm) {
        Optional<OurDriver> optionalOurDriver = ourDriverRepository.findById(id);
        optionalOurDriver.get().setDriverName(ourDriverForm.getDriverName());
        optionalOurDriver.get().setDriverSurname(ourDriverForm.getDriverSurname());
        optionalOurDriver.get().setDriverCar(ourDriverForm.getDriverCar());
        optionalOurDriver.get().setDriverSemitrailer(ourDriverForm.getDriverSemitrailer());
        optionalOurDriver.get().setInfo(ourDriverForm.getInfo());
        optionalOurDriver.get().setUser(ourDriverForm.getUser());
        optionalOurDriver.get().setActive(ourDriverForm.getActive());
        //optionalUser.get().setPassword(userForm.getPassword());

        ourDriverRepository.save(optionalOurDriver.get());
    }

    public List<Integer> soldByMtwInCurrentMonth(LocalDate date1) {

        return orderRepository.soldByMtwCurrentMonth(date1);
    }

    // public List<Order> getMonthRaportByPerson(LocalDate loadDate, Integer person) {
    //  return orderRepository.monthRaportByPerson(loadDate, person);
    //  }

    public List<Order> getMonthRaportByDriver(LocalDate loadDate1, LocalDate loadDate2, Integer person) {
        return orderRepository.monthRaportByDriver(loadDate1, loadDate2, person);
    }

    public List<Order> getMonthRaportByallDrivers(LocalDate loadDate1, LocalDate loadDate2) {
        return orderRepository.monthRaportByAllDrivers(loadDate1, loadDate2);
    }

    public List<LocalDate> getMonthYear() {

        int size = orderRepository.getMonthYear().size();
        List<String> lista = orderRepository.getMonthYear();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d-M-yyyy");
        List<LocalDate> input = new LinkedList<>();
        for (int i = 0; i < size; i++) {
            input.add(LocalDate.parse(lista.get(i), formatter));
        }
        return input;

    }


    //cztery raporty tygodniowe
    public Integer getBegaWeekly(LocalDate date1) {
        if (orderRepository.soldBegaGroupWeekly(date1) > 0) {
            return orderRepository.soldBegaGroupWeekly(date1);
        } else return 0;
    }

    public Integer getWojcikWeekly(LocalDate date1) {
        if (orderRepository.soldWojcikGroupWeekly(date1) > 0) {
            return orderRepository.soldWojcikGroupWeekly(date1);
        } else return 0;
    }

    public Integer getMondiExportWeekly(LocalDate date1) {
        if (orderRepository.soldMondiGroupExportWeekly(date1) > 0) {
            return orderRepository.soldMondiGroupExportWeekly(date1);
        } else return 0;
    }

    public Integer getMondiImportWeekly(LocalDate date1) {
        if (orderRepository.soldMondiGroupImportWeekly(date1) > 0) {
            return orderRepository.soldMondiGroupImportWeekly(date1);
        } else return 0;
    }

    public Integer getCountryWeekly(LocalDate date1) {
        if (orderRepository.soldCountryGroupWeekly(date1) > 0) {
            return orderRepository.soldCountryGroupWeekly(date1);
        } else return 0;
    }

    public Integer getOtherWeekly(LocalDate date1) {
        if (orderRepository.soldOtherGroupWeekly(date1) > 0) {
            return orderRepository.soldOtherGroupWeekly(date1);
        } else return 0;
    }

    public List<Object[]> getWeeklySalesInRange(LocalDate dateFrom, LocalDate dateTo) {
        return orderRepository.weeklySalesInRange(dateFrom, dateTo);
    }

    public List<Ban> getBansSorted() {
        return banRepository.findAllByOrderByStatusDescFreighterAsc();
    }

    public List<Ban> getBansSpedSorted() {
        return banRepository.findAllBanSped();
    }

    public List<FreighterBase> getFreighterBaseSorted() {
        return freighterBaseRepository.findAllByOrderByNameAsc();
    }

    public ActionResponse saveBan(BanForm banForm) {
        Ban banNew = new Ban();


        // Order orderNew = new Order();
        String freighter = banForm.getFreighter()
                .toUpperCase()
                .trim();
        if (banRepository.existsByFreighter(freighter)) {
            return ActionResponse.ZAKAZNOK;
        }
        banNew.setFreighter(freighter);
        banNew.setCity(banForm.getCity());
        banNew.setNip(banForm.getNip());
        banNew.setDescription(banForm.getDescription());
        banNew.setStatus("ZAKAZ");
        banNew.setTransOrSped(banForm.getTransOrSped());
        banNew.setQueryTime(LocalDateTime.now());

        // userNew.setPassword(userForm.getFreighterPerson());
        if (!banForm.getFreighter().isEmpty()) {
            banRepository.save(banNew);
            return ActionResponse.ZAKAZOK;
        }
        return ActionResponse.ZAKAZNOK;
    }

    /* public ActionResponse saveBanSped(BanForm banForm) {
         Ban banNew = new Ban();


         // Order orderNew = new Order();
         String freighter = banForm.getFreighter()
                 .toUpperCase()
                 .trim();
         if (banRepository.existsByFreighter(freighter)) {
             return ActionResponse.ZAKAZNOK;
         }
         banNew.setFreighter(freighter);
         banNew.setCity(banForm.getCity());
         banNew.setNip(banForm.getNip());
         banNew.setDescription(banForm.getDescription());
         banNew.setStatus("ZAKAZ");
         banNew.setTransOrSped(false);
         banNew.setQueryTime(LocalDateTime.now());

         // userNew.setPassword(userForm.getFreighterPerson());
         if (!banForm.getFreighter().isEmpty()) {
             banRepository.save(banNew);
             return ActionResponse.ZAKAZOK;
         }
         return ActionResponse.ZAKAZNOK;
     }
 */
    public void updateBan(Long id, BanForm banForm) {

        Optional<Ban> optionalBan = banRepository.findById(id);
        //   optionalBan.get().setFreighter(banForm.getFreighter());
        optionalBan.get().setCity(banForm.getCity());
        optionalBan.get().setNip(banForm.getNip());
        optionalBan.get().setDescription(banForm.getDescription());
        optionalBan.get().setStatus(banForm.getStatus());
        optionalBan.get().setTransOrSped(banForm.getTransOrSped());
        optionalBan.get().setQueryTime(LocalDateTime.now());
        //   optionalBan.get().setFreighterPhone(banForm.getFreighterPhone());

        banRepository.save(optionalBan.get());
    }

    public ActionResponse saveFreighterBase(FreighterBaseForm freighterBaseForm) {
        FreighterBase freighterBaseNew = new FreighterBase();


        // Order orderNew = new Order();
        String name = freighterBaseForm.getName()
                .toUpperCase()
                .trim();
        if (freighterBaseRepository.existsByName(name)) {
            return ActionResponse.ZAKAZNOK;
        }
        freighterBaseNew.setName(name);
        freighterBaseNew.setAddress(freighterBaseForm.getAddress());
        freighterBaseNew.setPerson(freighterBaseForm.getPerson());
        freighterBaseNew.setTelephone(freighterBaseForm.getTelephone());
        freighterBaseNew.setEmail(freighterBaseForm.getEmail());
        freighterBaseNew.setUser(freighterBaseForm.getUser());
        freighterBaseNew.setInfo(freighterBaseForm.getInfo());
        freighterBaseNew.setQueryTime(LocalDateTime.now());

        // userNew.setPassword(userForm.getFreighterPerson());
        if (!freighterBaseForm.getName().isEmpty()) {
            freighterBaseRepository.save(freighterBaseNew);
            return ActionResponse.OK;
        }
        return ActionResponse.ZAKAZNOK;
    }


   /* public void updateBanStatus(Long id, BanForm banForm) {

        Optional<Ban> optionalBan = banRepository.findById(id);
        // optionalBan.get().setFreighter(banForm.getFreighter());
        //optionalBan.get().setCity(banForm.getCity());
        //optionalBan.get().setNip(banForm.getNip());

        String test = optionalBan.get().getStatus();
        boolean isFound = test.contains("ZAKAZ"); // true


        if (isFound == true) {
            optionalBan.get().setStatus("OK");

        } else {
            optionalBan.get().setStatus("ZAKAZ");
        }

        optionalBan.get().setQueryTime(LocalDateTime.now());
        //   optionalBan.get().setFreighterPhone(banForm.getFreighterPhone());

        banRepository.save(optionalBan.get());
    }*/

    public void updateFreighterBase(Long id, FreighterBaseForm freighterBaseForm) {

        Optional<FreighterBase> optionalFreighterBase = freighterBaseRepository.findById(id);

        optionalFreighterBase.get().setName(freighterBaseForm.getName());
        optionalFreighterBase.get().setAddress(freighterBaseForm.getAddress());
        optionalFreighterBase.get().setPerson(freighterBaseForm.getPerson());
        optionalFreighterBase.get().setTelephone(freighterBaseForm.getTelephone());
        optionalFreighterBase.get().setEmail(freighterBaseForm.getEmail());
        optionalFreighterBase.get().setUser(freighterBaseForm.getUser());
        optionalFreighterBase.get().setInfo(freighterBaseForm.getInfo());
        optionalFreighterBase.get().setQueryTime(LocalDateTime.now());
        //   optionalBan.get().setFreighterPhone(banForm.getFreighterPhone());

        freighterBaseRepository.save(optionalFreighterBase.get());
    }

    public Ban getBanById(Long id) {
        Optional<Ban> optionalBan = banRepository.findById(id);
        if (optionalBan.isPresent()) {
            return optionalBan.get();
        }
        return null;
    }

    public FreighterBase getFreighterBaseById(Long id) {
        Optional<FreighterBase> optionalFreighterBase = freighterBaseRepository.findById(id);
        if (optionalFreighterBase.isPresent()) {
            return optionalFreighterBase.get();
        }
        return null;
    }

    public void deleteBanById(Long id) {

        banRepository.deleteById(id);

    }

    public void deleteFreighterBaseById(Long id) {

        freighterBaseRepository.deleteById(id);

    }

    public List<OurDriver> getDriversFreeWeek() {
        return ourDriverRepository.findDriversFreeWeek();
    }

    public List<OurDriver> getDriversFreeNextWeek() {
        return ourDriverRepository.findDriversFreeNextWeek();
    }

    public List<OurDriver> getDriversFreePreviousWeek() {
        return ourDriverRepository.findDriversFreePreviousWeek();
    }


    //RAPORTY
    public JasperPrint getMonthRaportByPerson(LocalDate loadDate, String person) throws FileNotFoundException, JRException {
        List<ReportMonthPerson> employees = orderRepository.monthRaportByPerson(loadDate, person);
        //Load file an compiles it
        //File file = ResourceUtils.getFile("classpath:reports\\raportmiesieczny.jrxml");
        //new ClassPathResource(filename).getInputStream();
        // JasperReport jasperReport = JasperCompileManager.compileReport(file.getAbsolutePath());

        JasperReport jasperReport = compileReportResource("/reports/raportmiesieczny.jrxml");
        //JRSaver.saveObject(jasperReport, "raportmiesieczny.jasper");


        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(employees);
        Map<String, Object> map = new HashMap<>();
        map.put("DATA_MIESIAC", loadDate.toString());
        map.put("SPEDYTOR", person);
        map.put("LOGO", getReportLogo());

        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, map, dataSource);

        return jasperPrint;

    }

    public byte[] getOfert() throws FileNotFoundException, JRException {
        List<Order> offers = orderRepository.findCurrentWeekNotSoldList();
        JasperReport jasperReport = compileReportResource("/reports/raportoferty.jrxml");
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(offers);
        Map<String, Object> map = new HashMap<>();
        map.put("LOGO", getReportLogo());

        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, map, dataSource);
        Exporter exporter = new JRDocxExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        ByteArrayOutputStream reportOutput = new ByteArrayOutputStream();
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(reportOutput));
        exporter.exportReport();
        return reportOutput.toByteArray();

    }

    private JasperReport compileReportResource(String resourcePath) throws FileNotFoundException, JRException {
        InputStream reportStream = getClass().getResourceAsStream(resourcePath);
        if (reportStream == null) {
            throw new FileNotFoundException("Jasper report resource not found: " + resourcePath);
        }

        try (InputStream stream = reportStream) {
            return JasperCompileManager.compileReport(stream);
        } catch (java.io.IOException exception) {
            throw new JRException("Unable to read Jasper report resource: " + resourcePath, exception);
        }
    }

    private InputStream getReportLogo() throws FileNotFoundException {
        InputStream logoStream = getClass().getResourceAsStream("/static/images/agro-truck-logo.jpg");
        if (logoStream == null) {
            throw new FileNotFoundException("Agro Truck report logo not found on the classpath.");
        }
        return logoStream;
    }

}
