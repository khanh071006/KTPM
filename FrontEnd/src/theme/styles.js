import { mode } from "@chakra-ui/theme-tools";

const blueMoon = {
  50: "#F2F7FE",
  100: "#E0EFFF",
  200: "#BBD9FA",
  300: "#88BBEF",
  400: "#5598DB",
  500: "#1955A5",
  600: "#174681",
  700: "#143863",
  800: "#123056",
  900: "#102449",
};

export const globalStyles = {
  colors: {
    brand: blueMoon,
    brandScheme: blueMoon,
    brandTabs: blueMoon,
    secondaryGray: {
      100: "#E0E5F2",
      200: "#E1E9F8",
      300: "#F4F7FE",
      400: "#E9EDF7",
      500: "#8F9BBA",
      600: "#A3AED0",
      700: "#707EAE",
      800: "#707EAE",
      900: "#1B2559",
    },
    red: {
      100: "#FEEFEE",
      500: "#EE5D50",
      600: "#E31A1A",
    },
    blue: blueMoon,
    orange: {
      100: "#FFF6DA",
      500: "#FFB547",
    },
    green: {
      100: "#E6FAF5",
      500: "#01B574",
    },
    navy: {
      50: "#d0dcfb",
      100: "#aac0fe",
      200: "#a3b9f8",
      300: "#728fea",
      400: "#3652ba",
      500: "#1b3bbb",
      600: "#24388a",
      700: "#1B254B",
      800: "#111c44",
      900: "#0b1437",
    },
    gray: {
      100: "#FAFCFE",
    },
  },
  styles: {
    global: (props) => ({
      body: {
        overflowX: "hidden",
        bg: mode("secondaryGray.300", "navy.900")(props),
        fontFamily: "'Be Vietnam Pro', sans-serif",  // ✅ Đổi dòng này
        letterSpacing: "-0.5px",
      },
      input: {
        color: "gray.700",
      },
      html: {
        fontFamily: "'Be Vietnam Pro', sans-serif",  // ✅ Đổi dòng này
      },
    }),
  },
};
