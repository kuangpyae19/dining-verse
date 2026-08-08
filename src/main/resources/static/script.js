const loginForm = document.getElementById("loginForm");

const usernameInput = document.getElementById("username");
const passwordInput = document.getElementById("password");

const usernameError = document.getElementById("usernameError");
const passwordError = document.getElementById("passwordError");

const loginMessage = document.getElementById("loginMessage");
const loginButton = document.getElementById("loginButton");

const passwordToggle = document.getElementById("passwordToggle");

/*

* Spring Boot login API.
*
* Do not write localhost here.
* This relative path works locally, through ngrok,
* and after cloud deployment.
  */
const LOGIN_API = "/api/auth/login";

/*

* Dashboard destination according to database role.
  */
const dashboardByRole = {
    WAITER: "/waiter.html",
    CASHIER: "/cashier.html",
    KITCHEN: "/kitchen.html",
    MANAGER: "/manager.html",
    OWNER: "/owner.html"
};

/*

* Show or hide password.
  */
passwordToggle.addEventListener("click", function () {

    const passwordIsVisible =
        passwordInput.type === "text";

    passwordInput.type =
        passwordIsVisible ? "password" : "text";

    passwordToggle.classList.toggle(
        "is-visible",
        !passwordIsVisible
    );

    passwordToggle.setAttribute(
        "aria-pressed",
        String(!passwordIsVisible)
    );

    passwordToggle.setAttribute(
        "aria-label",
        passwordIsVisible
            ? "Show password"
            : "Hide password"
    );
});

/*

* Login form submission.
  */
loginForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    clearMessages();

    const username = usernameInput.value.trim();
    const password = passwordInput.value;

    let formIsValid = true;

    if (!username) {
        usernameError.textContent =
            "Please enter your username.";


   formIsValid = false;


    }

    if (!password) {
        passwordError.textContent =
            "Please enter your password.";


   formIsValid = false;


    } else if (password.length < 4) {
        passwordError.textContent =
            "Password must contain at least 4 characters.";


   formIsValid = false;


    }

    if (!formIsValid) {
        return;
    }

    setLoading(true);

    try {


   const response = await fetch(LOGIN_API, {
       method: "POST",

       headers: {
           "Content-Type": "application/json"
       },

       /*
        * Keeps the Spring Security session cookie.
        */
       credentials: "include",

       body: JSON.stringify({
           username: username,
           password: password
       })
   });

   let data = {};

   try {
       data = await response.json();
   } catch (jsonError) {
       console.warn(
           "The server returned an empty or invalid JSON response."
       );
   }

   if (!response.ok) {
       throw new Error(
           data.message ||
           "Invalid username or password."
       );
   }

   /*
    * Supports role values such as:
    * WAITER
    * waiter
    * ROLE_WAITER
    */
   const role = String(
       data.role || data.userRole || ""
   )
       .trim()
       .toUpperCase()
       .replace("ROLE_", "");

   const destination = dashboardByRole[role];

   if (!destination) {
       throw new Error(
           "The account does not have a valid staff role."
       );
   }

   /*
    * Stores basic staff details for dashboard display.
    * Do not store the password.
    */
   sessionStorage.setItem(
       "restaurantUser",
       JSON.stringify({
           username: data.username || username,
           fullName: data.fullName || "",
           role: role
       })
   );

   showMessage(
       `Login successful. Opening ${role.toLowerCase()} dashboard...`,
       "success"
   );

   window.setTimeout(function () {
       window.location.href = destination;
   }, 500);

    } catch (error) {


   console.error("Login error:", error);

   if (error.message === "Failed to fetch") {
       showMessage(
           "Cannot connect to the Spring Boot server.",
           "error"
       );
   } else {
       showMessage(
           error.message,
           "error"
       );
   }


    } finally {
        setLoading(false);
    }
});

/*

* Removes old validation and login messages.
  */
function clearMessages() {
    usernameError.textContent = "";
    passwordError.textContent = "";

    loginMessage.textContent = "";
    loginMessage.className = "alert";
}

/*

* Displays login success or error message.
  */
function showMessage(message, type) {
    loginMessage.textContent = message;
    loginMessage.className = `alert ${type}`;
}

/*

* Controls the button loading animation.
  */
function setLoading(loading) {
    loginButton.disabled = loading;

    loginButton.classList.toggle(
        "loading",
        loading
    );
}
