
allowed_risk_levels = {
    "SAFE": {"LOW"},
    "ABUSIVE": {"MEDIUM", "HIGH"},
    "THREAT": {"MEDIUM", "HIGH"},
    "SUSPICIOUS": {"MEDIUM", "HIGH"}
}


def validate_result(classification, risk_level):
    if classification not in allowed_risk_levels:
        raise ValueError("Invalid classification.")

    if risk_level not in allowed_risk_levels[classification]:
        raise ValueError("Contradictory AI result.")

    return True


test_cases = [
    ("SAFE", "LOW", True),
    ("THREAT", "HIGH", True),
    ("ABUSIVE", "MEDIUM", True),
    ("SAFE", "HIGH", False)
]


for classification, risk_level, expected in test_cases:
    try:
        result = validate_result(classification, risk_level)
        actual = True
    except ValueError:
        actual = False

    assert actual == expected, (
        f"FAILED: {classification} + {risk_level}"
    )

    print(
        f"PASS: {classification} + {risk_level}"
        if actual else
        f"PASS: {classification} + {risk_level} correctly rejected"
    )

print("\nAll consistency tests passed!")
