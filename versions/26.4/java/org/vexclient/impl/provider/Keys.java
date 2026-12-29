package org.vexclient.impl.provider;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Minecraft 26.3 moved from GLFW to SDL, which numbers keys, mouse buttons and modifier bits
 * differently. VexClient keeps using GLFW numbers everywhere (so saved keybinds and the menus work
 * the same on every version) and translates here, where input comes in from and goes out to the game.
 */
public final class Keys {
   /** GLFW key code, SDL scancode: generated from the KEY_ constants of 26.2 (GLFW) and 26.3 (SDL). */
   private static final int[] TABLE = {
      48, 39, // KEY_0
      49, 30, // KEY_1
      50, 31, // KEY_2
      51, 32, // KEY_3
      52, 33, // KEY_4
      53, 34, // KEY_5
      54, 35, // KEY_6
      55, 36, // KEY_7
      56, 37, // KEY_8
      57, 38, // KEY_9
      65, 4, // KEY_A
      334, 87, // KEY_ADD
      39, 52, // KEY_APOSTROPHE
      66, 5, // KEY_B
      92, 49, // KEY_BACKSLASH
      259, 42, // KEY_BACKSPACE
      67, 6, // KEY_C
      280, 57, // KEY_CAPSLOCK
      44, 54, // KEY_COMMA
      68, 7, // KEY_D
      261, 76, // KEY_DELETE
      264, 81, // KEY_DOWN
      69, 8, // KEY_E
      269, 77, // KEY_END
      61, 46, // KEY_EQUALS
      256, 41, // KEY_ESCAPE
      70, 9, // KEY_F
      290, 58, // KEY_F1
      299, 67, // KEY_F10
      300, 68, // KEY_F11
      301, 69, // KEY_F12
      302, 104, // KEY_F13
      303, 105, // KEY_F14
      304, 106, // KEY_F15
      305, 107, // KEY_F16
      306, 108, // KEY_F17
      307, 109, // KEY_F18
      308, 110, // KEY_F19
      291, 59, // KEY_F2
      309, 111, // KEY_F20
      310, 112, // KEY_F21
      311, 113, // KEY_F22
      312, 114, // KEY_F23
      313, 115, // KEY_F24
      292, 60, // KEY_F3
      293, 61, // KEY_F4
      294, 62, // KEY_F5
      295, 63, // KEY_F6
      296, 64, // KEY_F7
      297, 65, // KEY_F8
      298, 66, // KEY_F9
      71, 10, // KEY_G
      96, 53, // KEY_GRAVE
      72, 11, // KEY_H
      268, 74, // KEY_HOME
      73, 12, // KEY_I
      260, 73, // KEY_INSERT
      74, 13, // KEY_J
      75, 14, // KEY_K
      76, 15, // KEY_L
      342, 226, // KEY_LALT
      91, 47, // KEY_LBRACKET
      341, 224, // KEY_LCONTROL
      263, 80, // KEY_LEFT
      340, 225, // KEY_LSHIFT
      77, 16, // KEY_M
      45, 45, // KEY_MINUS
      332, 85, // KEY_MULTIPLY
      78, 17, // KEY_N
      282, 83, // KEY_NUMLOCK
      320, 98, // KEY_NUMPAD0
      321, 89, // KEY_NUMPAD1
      322, 90, // KEY_NUMPAD2
      323, 91, // KEY_NUMPAD3
      324, 92, // KEY_NUMPAD4
      325, 93, // KEY_NUMPAD5
      326, 94, // KEY_NUMPAD6
      327, 95, // KEY_NUMPAD7
      328, 96, // KEY_NUMPAD8
      329, 97, // KEY_NUMPAD9
      330, 220, // KEY_NUMPADCOMMA
      335, 88, // KEY_NUMPADENTER
      336, 103, // KEY_NUMPADEQUALS
      79, 18, // KEY_O
      80, 19, // KEY_P
      267, 78, // KEY_PAGEDOWN
      266, 75, // KEY_PAGEUP
      284, 72, // KEY_PAUSE
      46, 55, // KEY_PERIOD
      283, 70, // KEY_PRINTSCREEN
      81, 20, // KEY_Q
      82, 21, // KEY_R
      346, 230, // KEY_RALT
      93, 48, // KEY_RBRACKET
      345, 228, // KEY_RCONTROL
      257, 40, // KEY_RETURN
      262, 79, // KEY_RIGHT
      344, 229, // KEY_RSHIFT
      83, 22, // KEY_S
      281, 71, // KEY_SCROLLLOCK
      59, 51, // KEY_SEMICOLON
      47, 56, // KEY_SLASH
      32, 44, // KEY_SPACE
      84, 23, // KEY_T
      258, 43, // KEY_TAB
      85, 24, // KEY_U
      265, 82, // KEY_UP
      86, 25, // KEY_V
      87, 26, // KEY_W
      88, 27, // KEY_X
      89, 28, // KEY_Y
      90, 29, // KEY_Z
      343, InputConstants.KEY_LGUI, // KEY_LSUPER
      347, InputConstants.KEY_RGUI, // KEY_RSUPER
   };
   private static final int[] TO_SDL = new int[512];
   private static final int[] TO_GLFW = new int[1024];

   static {
      java.util.Arrays.fill(TO_SDL, -1);
      java.util.Arrays.fill(TO_GLFW, -1);
      for (int i = 0; i < TABLE.length; i += 2) {
         int glfw = TABLE[i];
         int sdl = TABLE[i + 1];
         if (glfw >= 0 && glfw < TO_SDL.length) TO_SDL[glfw] = sdl;
         if (sdl >= 0 && sdl < TO_GLFW.length) TO_GLFW[sdl] = glfw;
      }
   }

   private Keys() {
   }

   /** A GLFW key code from VexClient's settings, as the game's SDL scancode (-1 if it has none). */
   public static int toGame(int key) {
      return key >= 0 && key < TO_SDL.length ? TO_SDL[key] : -1;
   }

   /** A game SDL scancode as the GLFW key code VexClient uses (-1 if it has none). */
   public static int toVex(int key) {
      return key >= 0 && key < TO_GLFW.length ? TO_GLFW[key] : -1;
   }

   /** SDL modifier bits (shift, ctrl, alt, gui, num, caps) as GLFW's. */
   public static int modifiersToVex(int modifiers) {
      int glfw = 0;
      if ((modifiers & 0x0003) != 0) glfw |= 0x01;
      if ((modifiers & 0x00C0) != 0) glfw |= 0x02;
      if ((modifiers & 0x0300) != 0) glfw |= 0x04;
      if ((modifiers & 0x0C00) != 0) glfw |= 0x08;
      if ((modifiers & 0x2000) != 0) glfw |= 0x10;
      if ((modifiers & 0x1000) != 0) glfw |= 0x20;
      return glfw;
   }

   /** SDL mouse buttons (1 left, 2 middle, 3 right, 4+ side) as GLFW's (0 left, 1 right, 2 middle, 3+ side). */
   public static int mouseButtonToVex(int button) {
      return switch (button) {
         case InputConstants.MOUSE_BUTTON_LEFT -> 0;
         case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
         case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
         default -> button - 1;
      };
   }

   /** A GLFW mouse button as SDL's. */
   public static int mouseButtonToGame(int button) {
      return switch (button) {
         case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
         case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
         case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
         default -> button + 1;
      };
   }
}
