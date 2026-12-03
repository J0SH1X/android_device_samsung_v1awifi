#!/system/bin/sh
# S Pen events -> Pen Command (org.n1memeline.pencommand accessibility service).
# The service watches files/trigger in its data dir; we write one word to it:
#   button = side button click while hovering (toggle pen menu)
#   double = double click (new action memo)
#   out/in = pen pulled out / put back (gpio-keys SW_PEN_INSERTED)
# Long press = plain screenshot. Without Pen Command installed: click =
# screenshot, double click = CREATE_NOTE (old behaviour).
PKG=org.n1memeline.pencommand
T=/data/user/0/$PKG/files/trigger

setup() {
	until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 2; done
	pm path $PKG >/dev/null 2>&1 || return
	svc=$PKG/.PenService
	cur=$(settings get secure enabled_accessibility_services)
	case "$cur" in
	*"$svc"*) ;;
	null|"") settings put secure enabled_accessibility_services "$svc" ;;
	*) settings put secure enabled_accessibility_services "$cur:$svc" ;;
	esac
	settings put secure accessibility_enabled 1
	# pen window: launch bounds only select freeform with freeform support on
	settings put global enable_freeform_support 1
}
setup &

send() {
	if [ -f "$T" ]; then
		echo "$1" > "$T"
	else
		case "$1" in
		button) input keyevent KEYCODE_SYSRQ ;;
		double) am start -a android.intent.action.CREATE_NOTE >/dev/null 2>&1 ;;
		esac
	fi
}

now() { date +%s%3N; }
down=0
last_up=0
pending=0
getevent -l | while read -r dev type code val; do
	case "$code" in
	BTN_STYLUS)
		t=$(now)
		if [ "$val" = DOWN ]; then
			down=$t
		elif [ "$val" = UP ]; then
			if [ $((t - down)) -ge 700 ]; then
				pending=0
				input keyevent KEYCODE_SYSRQ &
			elif [ $pending = 1 ] && [ $((t - last_up)) -lt 400 ]; then
				pending=0
				kill $timer 2>/dev/null
				send double &
			else
				pending=1
				last_up=$t
				( sleep 0.4; send button ) &
				timer=$!
			fi
		fi
		;;
	SW_PEN_INSERTED)
		case "$val" in
		*1) send in & ;;
		*0) send out & ;;
		esac
		;;
	esac
done
