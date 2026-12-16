# CapForge Studio examples

The Projects > Examples gallery reads `appinventor/appengine/war/static/examples/examples.json`.
This folder builds that file.

- `examples.py` describes every example (components and blocks) with the small DSL in `dsl.py`.
- `i18n/<lang>.txt` holds the texts for each language. Every file must have the same keys in the same order.
- `validate.py` checks property, method and event names against the compiled component list.

Build the components first (`ant` in `appinventor/`), then from the repository root:

```
python3 appinventor/misc/examples/validate.py
python3 appinventor/misc/examples/gen.py appinventor/appengine/war/static/examples/examples.json
```
