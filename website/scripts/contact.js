/*

    Client-side contact form behavior

    How it works:
    - Prevents the default form submit so the page does not refresh
    - Validates that all fields have values

*/

const contactForm = document.getElementById("contactForm");

if (contactForm) {
    contactForm.addEventListener("submit", function (event) {
        event.preventDefault();

        const name = document.getElementById("name").value.trim();
        const email = document.getElementById("email").value.trim();
        const subject = document.getElementById("subject").value.trim();
        const message = document.getElementById("message").value.trim();

        if (!name || !email || !subject || !message) {
            alert("Please fill out all fields.");
            return;
        }

        alert(`Thank you, ${name}! Your message has been sent.`);
        this.reset();
    });
}
