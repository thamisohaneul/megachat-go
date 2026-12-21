
with open('app/src/main/java/com/example/ui/screens/PeepsProfileAndAuthScreen.kt', 'r') as f:
    text = f.read()

stack = []
for i, char in enumerate(text):
    line_no = text[:i].count('\n') + 1
    if char == '{':
        stack.append(line_no)
    elif char == '}':
        if not stack:
            print(f"Extra '}}' at line {line_no}")
        else:
            stack.pop()
print(f"Remaining unclosed '{{' count: {len(stack)}")
if stack:
    print(f"Last 10 unclosed '{{' opened at lines: {stack[-10:]}")
