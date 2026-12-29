package pl.lukabrasi.transportapp.auth.services;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;
import pl.lukabrasi.transportapp.auth.forms.LoginForm;
import pl.lukabrasi.transportapp.auth.repositories.UserRepository;
import pl.lukabrasi.transportapp.controller.UserController;
import pl.lukabrasi.transportapp.form.UserForm;
import pl.lukabrasi.transportapp.model.User;
import pl.lukabrasi.transportapp.service.OrderService;

import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class UserAccessControlTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private UserService userService;

    private UserSession userSession;
    private UserController userController;

    @Before
    public void setUp() {
        userSession = new UserSession();
        userController = new UserController(userSession, orderService, userService);
    }

    @Test
    public void inactiveUserCannotLogIn() {
        User user = new User();
        user.setActive(false);
        when(userRepository.findByUserName("disabled")).thenReturn(Optional.of(user));

        UserService service = new UserService(userRepository, userSession);
        LoginForm loginForm = new LoginForm();
        loginForm.setUserName("disabled");
        loginForm.setPassword("password");

        assertEquals(UserService.LoginResponse.BANNED, service.login(loginForm));
        assertFalse(userSession.isLogin());
    }

    @Test
    public void nonAdminCannotUpdateAnotherAccount() {
        setLoggedInUser(1L, "0");

        assertEquals("redirect:/", userController.updateUser(2L, new UserForm()));
        verifyZeroInteractions(userService);
    }

    @Test
    public void nonAdminCannotChangeOwnRoleOrActiveState() {
        setLoggedInUser(1L, "0");
        UserForm userForm = new UserForm();
        userForm.setRole("3");
        userForm.setActive(true);

        userController.updateUser(1L, userForm);

        assertNull(userForm.getRole());
        assertNull(userForm.getActive());
        verify(userService).updateUser(1L, userForm);
    }

    @Test
    public void adminCanDeactivateAnAccountWithUncheckedCheckbox() {
        setLoggedInUser(1L, "3");
        UserForm userForm = new UserForm();

        userController.updateUser(2L, userForm);

        assertEquals(Boolean.FALSE, userForm.getActive());
        verify(userService).updateUser(2L, userForm);
    }

    private void setLoggedInUser(Long id, String role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        userSession.setUserEntity(user);
        userSession.setLogin(true);
    }
}
