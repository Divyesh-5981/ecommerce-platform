# 0031. Light or dark is chosen on the server

**Status:** Accepted, 18 December 2026

**Chosen:** a cookie `theme` holds `light` or `dark`. With no cookie, the page follows the device. The server reads the cookie and writes `data-theme` on `<html>`, so the first picture already has the right colors.

**The switch is a form.** Each button sends the form to a server action that sets the cookie. So it also works before the JavaScript has loaded. The cookie is `httpOnly`, because no script needs to read it.

**Also considered:** the popular way, a small script in the head that reads local storage before the page paints.

**Why not:** our security policy allows only scripts with the nonce of the request ([0023](0023-content-security-policy-with-a-nonce.md)). An extra inline script makes that harder. The page is rendered on every request anyway, so the server can decide.

**How the colors switch:** each token is written once with CSS `light-dark(light, dark)`. The browser picks the value from `color-scheme`. There is no second list of dark colors to keep in step.
