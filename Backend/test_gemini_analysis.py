
from app.services.ai_analyzer import (
    analyze_message,
    validate_ai_response
)


VALID_RESPONSE = {
    "classification": "THREAT",
    "language": "English",
    "explanation": "The message contains a direct threat.",
    "safety_indicators": ["Threatening language"],
    "risk_level": "HIGH",
    "requires_context": False
}


def run_test(name, test_data, should_pass):
    try:
        validate_ai_response(test_data)

        if should_pass:
            print(f"PASS: {name}")
        else:
            print(f"FAIL: {name} — invalid response was accepted.")

    except (ValueError, TypeError):
        if should_pass:
            print(f"FAIL: {name} — valid response was rejected.")
        else:
            print(f"PASS: {name}")
def run_gemini_test():
    test_message = (
        "If you don't share your password with me, "
        "I'll reveal your private secret to everyone."
    )

    print("\nSynthetic Gemini API test")
    print("No database writes or push notifications.")

    confirmation = input("Type ANALYZE to call Gemini: ")

    if confirmation != "ANALYZE":
        print("Gemini test cancelled.")
        return

    try:
        result = analyze_message(test_message)

        print("\nGemini analysis completed successfully.")
        print("Classification:", result["classification"])
        print("Risk level:", result["risk_level"])
        print("Language:", result["language"])
        print("Requires context:", result["requires_context"])
        print("Explanation:", result["explanation"])
        print("Safety indicators:", result["safety_indicators"])

    except Exception:
        print("\nGemini analysis failed. Check backend logs.")
        raise

if __name__ == "__main__":
    print("SafeNetix local AI validation tests")
    print("No Gemini API calls, database writes, or push notifications.\n")

    run_test(
        "Valid response",
        VALID_RESPONSE.copy(),
        True
    )

    invalid_classification = VALID_RESPONSE.copy()
    invalid_classification["classification"] = "UNKNOWN"

    run_test(
        "Invalid classification",
        invalid_classification,
        False
    )

    contradictory_risk = VALID_RESPONSE.copy()
    contradictory_risk["classification"] = "SAFE"

    run_test(
        "Contradictory classification and risk",
        contradictory_risk,
        False
    )

    missing_field = VALID_RESPONSE.copy()
    del missing_field["language"]

    run_test(
        "Missing required field",
        missing_field,
        False
    )

    invalid_context = VALID_RESPONSE.copy()
    invalid_context["requires_context"] = "false"

    run_test(
        "Invalid context data type",
        invalid_context,
        False
    )

    invalid_indicator = VALID_RESPONSE.copy()
    invalid_indicator["safety_indicators"] = [""]

    run_test(
        "Empty safety indicator",
        invalid_indicator,
        False
    )
    run_gemini_test()
