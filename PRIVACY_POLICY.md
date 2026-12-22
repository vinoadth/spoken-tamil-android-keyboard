# Privacy Policy

**App:** Standard Spoken Tamil Keyboard (`com.standardspokentamil.spokentamilkeyboard`)

**Last updated:** 22 December 2026

Standard Spoken Tamil Keyboard ("the app", "we") is an on-screen keyboard for
typing Tamil in the Standard Spoken Tamil romanization. This policy explains
what the app does and does not do with your information. In short: **the app
does not collect, store, or share any personal data, and it works entirely
offline.**

## Data we collect

**None.** The app does not collect, transmit, or sell any personal data.

- It does **not** request the Internet permission and makes **no** network
  connections.
- It contains **no** analytics, advertising, tracking, or crash-reporting SDKs.
- It does **not** create user accounts and asks for no personal information.

## What you type

As an input method, the app must process the characters you type in order to
display them and to offer word suggestions. This processing happens entirely on
your device, in memory, while you are typing.

- The app does **not** save, log, or upload the text you type.
- Word suggestions are produced from a fixed language model that is bundled
  inside the app (`language_model.tsv`). It is read-only and is **not**
  personalized, updated, or built from anything you type.
- To suggest the next word, the app reads the few words directly before the
  cursor in the text field you are typing in. They are used in memory for that
  suggestion only. This is not done in password, e-mail address, or web address
  fields.
- The app has **no** learning/personal-dictionary feature that records your
  words, and it does not retain typed text after it is passed to the app you are
  typing in.

Passwords and other content in fields marked sensitive by other apps are handled
by the Android system in the usual way and are never stored by this app.

## Permissions

The app binds to the Android input-method system (`BIND_INPUT_METHOD`) so it can
function as a keyboard. It requests **no** other runtime permissions — no
contacts, location, microphone, camera, storage, or Internet access.

## Data sharing

Because the app collects no data, there is nothing to share. No data is sent to
us or to any third party.

## Children's privacy

The app collects no personal information from anyone, including children.

## Changes to this policy

If this policy changes, the updated version will be published at the same
location as this document, with a new "Last updated" date.

## Contact

For questions about this policy, please open an issue at:
<https://github.com/vinoadth/spoken-tamil-android-keyboard/issues>
